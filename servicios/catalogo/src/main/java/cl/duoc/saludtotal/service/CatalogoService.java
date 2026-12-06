package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.EspecialidadRequest;
import cl.duoc.saludtotal.dto.MedicoRequest;
import cl.duoc.saludtotal.exception.ConflictoException;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Especialidad;
import cl.duoc.saludtotal.model.Medico;
import cl.duoc.saludtotal.repository.EspecialidadRepository;
import cl.duoc.saludtotal.repository.MedicoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogoService {

    private final EspecialidadRepository especialidades;
    private final MedicoRepository medicos;

    public CatalogoService(EspecialidadRepository especialidades, MedicoRepository medicos) {
        this.especialidades = especialidades;
        this.medicos = medicos;
    }

    // ---------- Especialidades ----------

    public List<Especialidad> listarEspecialidades() {
        return especialidades.findAll();
    }

    public Especialidad obtenerEspecialidad(Long id) {
        return especialidades.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Especialidad no encontrada: " + id));
    }

    public Especialidad crearEspecialidad(EspecialidadRequest req) {
        String nombre = req.nombre().trim();
        if (especialidades.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe la especialidad: " + nombre);
        }
        return especialidades.save(new Especialidad(null, nombre));
    }

    public Especialidad actualizarEspecialidad(Long id, EspecialidadRequest req) {
        Especialidad e = obtenerEspecialidad(id);
        String nombre = req.nombre().trim();
        if (!e.getNombre().equalsIgnoreCase(nombre) && especialidades.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe la especialidad: " + nombre);
        }
        e.setNombre(nombre);
        return especialidades.save(e);
    }

    public void eliminarEspecialidad(Long id) {
        Especialidad e = obtenerEspecialidad(id);
        if (medicos.existsByEspecialidadIdAndActivoTrue(id)) {
            throw new ConflictoException("No se puede eliminar: la especialidad tiene médicos activos");
        }
        especialidades.delete(e);
    }

    // ---------- Médicos ----------

    public List<Medico> listarMedicos(Long especialidadId) {
        return especialidadId == null
                ? medicos.findByActivoTrue()
                : medicos.findByEspecialidadIdAndActivoTrue(especialidadId);
    }

    public Medico obtenerMedico(Long id) {
        return medicos.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Médico no encontrado: " + id));
    }

    public Medico crearMedico(MedicoRequest req) {
        Medico m = new Medico();
        copiar(m, req);
        m.setActivo(true);
        return medicos.save(m);
    }

    public Medico actualizarMedico(Long id, MedicoRequest req) {
        Medico m = obtenerMedico(id);
        copiar(m, req);
        return medicos.save(m);
    }

    public void darDeBajaMedico(Long id) {
        Medico m = obtenerMedico(id);
        m.setActivo(false);
        medicos.save(m);
    }

    public Medico actualizarValorConsulta(Long id, Integer valor) {
        Medico m = obtenerMedico(id);
        m.setValorConsulta(valor);
        return medicos.save(m);
    }

    private void copiar(Medico m, MedicoRequest req) {
        if (req.horaInicio().compareTo(req.horaFin()) >= 0) {
            throw new ReglaNegocioException("La hora de inicio debe ser anterior a la hora de término");
        }
        m.setNombre(req.nombre().trim());
        m.setEspecialidad(obtenerEspecialidad(req.especialidadId()));
        m.setValorConsulta(req.valorConsulta());
        m.setHoraInicio(req.horaInicio());
        m.setHoraFin(req.horaFin());
        m.setDuracionMinutos(req.duracionMinutos());
    }
}