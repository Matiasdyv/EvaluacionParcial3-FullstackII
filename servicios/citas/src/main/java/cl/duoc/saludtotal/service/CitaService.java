package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.client.CatalogoClient;
import cl.duoc.saludtotal.dto.CitaRequest;
import cl.duoc.saludtotal.dto.MedicoCatalogo;
import cl.duoc.saludtotal.exception.ConflictoException;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Cita;
import cl.duoc.saludtotal.model.EstadoCita;
import cl.duoc.saludtotal.repository.CitaRepository;
import cl.duoc.saludtotal.security.UsuarioToken;
import org.springframework.stereotype.Service;
import cl.duoc.saludtotal.model.EstadoPago;
import cl.duoc.saludtotal.repository.PagoRepository;
import cl.duoc.saludtotal.dto.CitaResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
public class CitaService {

    private final CitaRepository citas;
    private final CatalogoClient catalogo;
    private final PagoRepository pagos;


    public CitaService(CitaRepository citas, CatalogoClient catalogo, PagoRepository pagos) {
        this.citas = citas;
        this.catalogo = catalogo;
        this.pagos = pagos;
    }

    public Cita agendar(UsuarioToken usuario, CitaRequest req) {
        MedicoCatalogo medico = catalogo.obtenerMedico(req.medicoId());
        if (!medico.activo()) {
            throw new ReglaNegocioException("El médico no está disponible.");
        }

        // la hora debe estar dentro del horario de atención del médico
        if (medico.horaInicio() != null && medico.horaFin() != null) {
            LocalTime inicio = LocalTime.parse(medico.horaInicio());
            LocalTime fin = LocalTime.parse(medico.horaFin());
            if (req.hora().isBefore(inicio) || !req.hora().isBefore(fin)) {
                throw new ReglaNegocioException(
                        medico.nombre() + " atiende de " + medico.horaInicio() + " a " + medico.horaFin() + ".");
            }
        }

        // un médico no puede tener 2 citas activas a la misma fecha y hora
        if (citas.existsByMedicoIdAndFechaAndHoraAndEstadoNot(
                medico.id(), req.fecha(), req.hora(), EstadoCita.CANCELADA)) {
            throw new ConflictoException("Ese horario ya está reservado.");
        }

        Cita c = new Cita();
        c.setPacienteId(usuario.id());
        c.setPacienteNombre(usuario.nombre());
        c.setPacienteEmail(usuario.email());
        c.setMedicoId(medico.id());
        c.setMedicoNombre(medico.nombre());
        c.setEspecialidad(medico.especialidad().nombre());
        c.setValorConsulta(medico.valorConsulta() == null ? 0 : medico.valorConsulta());
        c.setFecha(req.fecha());
        c.setHora(req.hora());
        c.setObservaciones(req.observaciones());
        return citas.save(c);
    }

    /** Listado general (ADMIN) con filtros opcionales. */
    public List<Cita> listar(EstadoCita estado, LocalDate desde, LocalDate hasta, Long medicoId) {
        return citas.findAll().stream()
                .filter(c -> estado == null || c.getEstado() == estado)
                .filter(c -> desde == null || !c.getFecha().isBefore(desde))
                .filter(c -> hasta == null || !c.getFecha().isAfter(hasta))
                .filter(c -> medicoId == null || c.getMedicoId().equals(medicoId))
                .sorted(Comparator.comparing(Cita::getFecha).thenComparing(Cita::getHora).reversed())
                .toList();
    }

    public List<Cita> listarDelPaciente(UsuarioToken usuario) {
        return citas.findByPacienteIdOrderByFechaDescHoraDesc(usuario.id());
    }

    public Cita obtener(Long id, UsuarioToken usuario) {
        Cita c = buscar(id);
        verificarAcceso(c, usuario);
        return c;
    }

    public Cita cambiarEstado(Long id, EstadoCita estado) {
        Cita c = buscar(id);
        c.setEstado(estado);
        return citas.save(c);
    }

    /** El paciente confirma una cita suya que está SOLICITADA. */
    public Cita confirmarPropia(Long id, UsuarioToken usuario) {
        Cita c = buscarPropia(id, usuario);
        if (c.getEstado() != EstadoCita.SOLICITADA) {
            throw new ReglaNegocioException("Solo se pueden confirmar citas solicitadas.");
        }
        c.setEstado(EstadoCita.CONFIRMADA);
        return citas.save(c);
    }

    /** El paciente cancela una cita suya que está SOLICITADA o CONFIRMADA. */
    public Cita cancelarPropia(Long id, UsuarioToken usuario) {
        Cita c = buscarPropia(id, usuario);
        if (c.getEstado() != EstadoCita.SOLICITADA && c.getEstado() != EstadoCita.CONFIRMADA) {
            throw new ReglaNegocioException("Esta cita ya no se puede cancelar.");
        }

        if (pagos.findByCitaId(id).filter(p -> p.getEstado() == EstadoPago.PAGADO).isPresent()) {
            throw new ReglaNegocioException("La cita está pagada: solicita la devolución para cancelarla.");
        }

        c.setEstado(EstadoCita.CANCELADA);
        return citas.save(c);
    }

    /** El ADMIN elimina una cita que ya está cancelada o inasistida. */
    public void eliminar(Long id) {
        Cita c = buscar(id);
        if (c.getEstado() != EstadoCita.CANCELADA && c.getEstado() != EstadoCita.INASISTIDA) {
            throw new ReglaNegocioException("Solo se pueden eliminar citas canceladas o inasistidas.");
        }
        citas.delete(c);
    }
    
        /** Convierte la cita en su respuesta, agregando si está pagada o devuelta. */
    public CitaResponse aRespuesta(Cita c) {
        String estadoPago = pagos.findByCitaId(c.getId()).map(p -> p.getEstado().name()).orElse(null);
        return CitaResponse.de(c, estadoPago);
    }

    private Cita buscar(Long id) {
        return citas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada: " + id));
    }

    /** Si la cita es de otro paciente, responde "no encontrada" para no revelar que existe. */
    private Cita buscarPropia(Long id, UsuarioToken usuario) {
        Cita c = buscar(id);
        if (!c.getPacienteId().equals(usuario.id())) {
            throw new RecursoNoEncontradoException("Cita no encontrada: " + id);
        }
        return c;
    }

    private void verificarAcceso(Cita c, UsuarioToken usuario) {
        if (!usuario.admin() && !c.getPacienteId().equals(usuario.id())) {
            throw new RecursoNoEncontradoException("Cita no encontrada: " + c.getId());
        }
    }
}