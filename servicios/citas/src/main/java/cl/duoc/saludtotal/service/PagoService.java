package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.exception.ConflictoException;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Cita;
import cl.duoc.saludtotal.model.EstadoCita;
import cl.duoc.saludtotal.model.EstadoPago;
import cl.duoc.saludtotal.model.MetodoPago;
import cl.duoc.saludtotal.model.Pago;
import cl.duoc.saludtotal.repository.CitaRepository;
import cl.duoc.saludtotal.repository.PagoRepository;
import cl.duoc.saludtotal.security.UsuarioToken;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PagoService {

    /** Con al menos estas horas de anticipación la devolución es del 100%; si no, del 50%. */
    public static final int HORAS_DEVOLUCION_COMPLETA = 24;

    private final PagoRepository pagos;
    private final CitaRepository citas;
    private final CitaService citaService;

    public PagoService(PagoRepository pagos, CitaRepository citas, CitaService citaService) {
        this.pagos = pagos;
        this.citas = citas;
        this.citaService = citaService;
    }

    public Pago pagar(Long citaId, MetodoPago metodo, UsuarioToken usuario) {
        Cita c = citaService.obtener(citaId, usuario);
        if (c.getEstado() != EstadoCita.SOLICITADA && c.getEstado() != EstadoCita.CONFIRMADA) {
            throw new ReglaNegocioException("Solo se pueden pagar citas solicitadas o confirmadas.");
        }
        if (pagos.findByCitaId(citaId).isPresent()) {
            throw new ConflictoException("Esta cita ya fue pagada.");
        }

        Pago p = new Pago();
        p.setCitaId(citaId);
        p.setMonto(c.getValorConsulta());
        p.setMetodo(metodo);
        p = pagos.save(p);
        p.setNumeroBoleta(String.format("B-%06d", p.getId()));
        p = pagos.save(p);

        if (c.getEstado() == EstadoCita.SOLICITADA) {
            c.setEstado(EstadoCita.CONFIRMADA);
            citas.save(c);
        }
        return p;
    }

    public Pago boleta(Long citaId, UsuarioToken usuario) {
        citaService.obtener(citaId, usuario);
        return pagos.findByCitaId(citaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cita no tiene un pago registrado."));
    }

    public Pago devolver(Long citaId, UsuarioToken usuario) {
        Cita c = citaService.obtener(citaId, usuario);
        Pago p = pagos.findByCitaId(citaId)
                .orElseThrow(() -> new ReglaNegocioException("La cita no tiene un pago que devolver."));
        if (p.getEstado() == EstadoPago.DEVUELTO) {
            throw new ConflictoException("Este pago ya fue devuelto.");
        }
        if (c.getEstado() != EstadoCita.SOLICITADA && c.getEstado() != EstadoCita.CONFIRMADA) {
            throw new ReglaNegocioException("Solo se puede devolver el pago de citas pendientes.");
        }

        LocalDateTime inicio = LocalDateTime.of(c.getFecha(), c.getHora());
        boolean conAnticipacion = LocalDateTime.now().isBefore(inicio.minusHours(HORAS_DEVOLUCION_COMPLETA));
        p.setMontoDevuelto(conAnticipacion ? p.getMonto() : p.getMonto() / 2);
        p.setFechaDevolucion(LocalDateTime.now());
        p.setEstado(EstadoPago.DEVUELTO);
        pagos.save(p);

        c.setEstado(EstadoCita.CANCELADA);
        citas.save(c);
        return p;
    }

    public List<Pago> listar() {
        return pagos.findAll(Sort.by(Sort.Direction.DESC, "fechaPago"));
    }
}