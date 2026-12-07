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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock PagoRepository pagos;
    @Mock CitaRepository citas;
    @Mock CitaService citaService;
    @InjectMocks PagoService servicio;

    private final UsuarioToken paciente = new UsuarioToken(7L, "ana@mail.com", "Ana", false);

    private Cita cita(EstadoCita estado, LocalDateTime inicio) {
        Cita c = new Cita();
        c.setId(10L);
        c.setPacienteId(7L);
        c.setValorConsulta(30000);
        c.setFecha(inicio.toLocalDate());
        c.setHora(inicio.toLocalTime());
        c.setEstado(estado);
        return c;
    }

    private Cita citaLejana(EstadoCita estado) {
        return cita(estado, LocalDateTime.now().plusDays(10));
    }

    private Pago pago(EstadoPago estado) {
        Pago p = new Pago();
        p.setId(5L);
        p.setCitaId(10L);
        p.setMonto(30000);
        p.setMetodo(MetodoPago.TARJETA);
        p.setEstado(estado);
        return p;
    }

    // ---------- Pagar ----------

    @Test
    void pagarEmiteLaBoletaConElValorDeLaCitaYLaConfirma() {
        Cita c = citaLejana(EstadoCita.SOLICITADA);
        when(citaService.obtener(10L, paciente)).thenReturn(c);
        when(pagos.findByCitaId(10L)).thenReturn(Optional.empty());
        when(pagos.save(any(Pago.class))).thenAnswer(i -> {
            Pago p = i.getArgument(0);
            if (p.getId() == null) p.setId(5L);
            return p;
        });

        Pago p = servicio.pagar(10L, MetodoPago.TARJETA, paciente);

        assertEquals(30000, p.getMonto());
        assertEquals("B-000005", p.getNumeroBoleta());
        assertEquals(EstadoPago.PAGADO, p.getEstado());
        assertEquals(EstadoCita.CONFIRMADA, c.getEstado());
        verify(citas).save(c);
    }

    @Test
    void pagarUnaCitaYaConfirmadaNoCambiaSuEstado() {
        Cita c = citaLejana(EstadoCita.CONFIRMADA);
        when(citaService.obtener(10L, paciente)).thenReturn(c);
        when(pagos.findByCitaId(10L)).thenReturn(Optional.empty());
        when(pagos.save(any(Pago.class))).thenAnswer(i -> {
            Pago p = i.getArgument(0);
            if (p.getId() == null) p.setId(6L);
            return p;
        });

        servicio.pagar(10L, MetodoPago.EFECTIVO, paciente);

        assertEquals(EstadoCita.CONFIRMADA, c.getEstado());
        verify(citas, never()).save(any());
    }

    @Test
    void pagarUnaCitaCanceladaDaReglaDeNegocio() {
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.CANCELADA));

        assertThrows(ReglaNegocioException.class, () -> servicio.pagar(10L, MetodoPago.TARJETA, paciente));
        verify(pagos, never()).save(any());
    }

    @Test
    void pagarDosVecesLaMismaCitaDaConflicto() {
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.CONFIRMADA));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(pago(EstadoPago.PAGADO)));

        assertThrows(ConflictoException.class, () -> servicio.pagar(10L, MetodoPago.TARJETA, paciente));
    }

    // ---------- Boleta ----------

    @Test
    void laBoletaDeUnaCitaSinPagoDaNoEncontrado() {
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.SOLICITADA));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.boleta(10L, paciente));
    }

    @Test
    void laBoletaDeUnaCitaPagadaSeEntrega() {
        Pago p = pago(EstadoPago.PAGADO);
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.CONFIRMADA));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(p));

        assertSame(p, servicio.boleta(10L, paciente));
    }

    // ---------- Devolución ----------

    @Test
    void devolverConMasDe24HorasDeAnticipacionDevuelveEl100() {
        Cita c = citaLejana(EstadoCita.CONFIRMADA);
        Pago p = pago(EstadoPago.PAGADO);
        when(citaService.obtener(10L, paciente)).thenReturn(c);
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(p));

        Pago r = servicio.devolver(10L, paciente);

        assertEquals(EstadoPago.DEVUELTO, r.getEstado());
        assertEquals(30000, r.getMontoDevuelto());
        assertNotNull(r.getFechaDevolucion());
        assertEquals(EstadoCita.CANCELADA, c.getEstado());
    }

    @Test
    void devolverConMenosDe24HorasDeAnticipacionDevuelveElCincuentaPorCiento() {
        Cita c = cita(EstadoCita.CONFIRMADA, LocalDateTime.now().plusHours(2));
        Pago p = pago(EstadoPago.PAGADO);
        when(citaService.obtener(10L, paciente)).thenReturn(c);
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(p));

        Pago r = servicio.devolver(10L, paciente);

        assertEquals(15000, r.getMontoDevuelto());
        assertEquals(EstadoCita.CANCELADA, c.getEstado());
    }

    @Test
    void devolverUnaCitaSinPagoDaReglaDeNegocio() {
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.SOLICITADA));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> servicio.devolver(10L, paciente));
    }

    @Test
    void devolverUnPagoYaDevueltoDaConflicto() {
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.CANCELADA));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(pago(EstadoPago.DEVUELTO)));

        assertThrows(ConflictoException.class, () -> servicio.devolver(10L, paciente));
    }

    @Test
    void devolverElPagoDeUnaCitaYaAtendidaDaReglaDeNegocio() {
        Pago p = pago(EstadoPago.PAGADO);
        when(citaService.obtener(10L, paciente)).thenReturn(citaLejana(EstadoCita.ATENDIDA));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(p));

        assertThrows(ReglaNegocioException.class, () -> servicio.devolver(10L, paciente));
        assertEquals(EstadoPago.PAGADO, p.getEstado());
    }

    // ---------- Listar ----------

    @Test
    void listarDevuelveLosPagosOrdenadosPorFecha() {
        when(pagos.findAll(any(Sort.class))).thenReturn(List.of(pago(EstadoPago.PAGADO)));

        assertEquals(1, servicio.listar().size());
    }
}