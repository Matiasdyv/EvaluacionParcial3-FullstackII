package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.ReporteResumen;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Cita;
import cl.duoc.saludtotal.model.EstadoCita;
import cl.duoc.saludtotal.model.EstadoPago;
import cl.duoc.saludtotal.model.Pago;
import cl.duoc.saludtotal.repository.PagoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock CitaService citaService;
    @Mock PagoRepository pagos;
    @InjectMocks ReporteService servicio;

    private Cita cita(Long id, Long medicoId, String medico, EstadoCita estado) {
        Cita c = new Cita();
        c.setId(id);
        c.setMedicoId(medicoId);
        c.setMedicoNombre(medico);
        c.setEspecialidad("Pediatría");
        c.setEstado(estado);
        return c;
    }

    private Pago pago(Long citaId, int monto, Integer devuelto) {
        Pago p = new Pago();
        p.setCitaId(citaId);
        p.setMonto(monto);
        p.setEstado(devuelto == null ? EstadoPago.PAGADO : EstadoPago.DEVUELTO);
        p.setMontoDevuelto(devuelto);
        return p;
    }

    @Test
    void elResumenCuentaLasCitasPorEstado() {
        when(citaService.listar(null, null, null, null)).thenReturn(List.of(
                cita(1L, 3L, "Dr. López", EstadoCita.CONFIRMADA),
                cita(2L, 3L, "Dr. López", EstadoCita.CANCELADA),
                cita(3L, 3L, "Dr. López", EstadoCita.ATENDIDA)));
        when(pagos.findAll()).thenReturn(List.of());

        ReporteResumen r = servicio.resumen(null, null);

        assertEquals(3, r.totalCitas());
        assertEquals(1L, (long) r.citasPorEstado().get("CONFIRMADA"));
        assertEquals(1L, (long) r.citasPorEstado().get("CANCELADA"));
        assertEquals(0L, (long) r.citasPorEstado().get("SOLICITADA"));
    }

    @Test
    void losIngresosNetosDescuentanLasDevoluciones() {
        when(citaService.listar(null, null, null, null)).thenReturn(List.of(
                cita(1L, 3L, "Dr. López", EstadoCita.ATENDIDA),
                cita(2L, 3L, "Dr. López", EstadoCita.CANCELADA)));
        when(pagos.findAll()).thenReturn(List.of(pago(1L, 30000, null), pago(2L, 30000, 15000)));

        ReporteResumen r = servicio.resumen(null, null);

        assertEquals(60000L, r.ingresosBrutos());
        assertEquals(15000L, r.devoluciones());
        assertEquals(45000L, r.ingresosNetos());
    }

    @Test
    void elDetallePorMedicoSeOrdenaDeMayorAMenorIngreso() {
        when(citaService.listar(null, null, null, null)).thenReturn(List.of(
                cita(1L, 3L, "Dr. López", EstadoCita.ATENDIDA),
                cita(2L, 4L, "Dra. Soto", EstadoCita.ATENDIDA)));
        when(pagos.findAll()).thenReturn(List.of(pago(1L, 30000, null), pago(2L, 50000, null)));

        ReporteResumen r = servicio.resumen(null, null);

        assertEquals(2, r.porMedico().size());
        assertEquals(4L, r.porMedico().get(0).medicoId());
        assertEquals(50000L, r.porMedico().get(0).ingresosNetos());
        assertEquals(3L, r.porMedico().get(1).medicoId());
    }

    @Test
    void elDetallePorMedicoCuentaCitasYAtendidas() {
        when(citaService.listar(null, null, null, null)).thenReturn(List.of(
                cita(1L, 3L, "Dr. López", EstadoCita.ATENDIDA),
                cita(2L, 3L, "Dr. López", EstadoCita.CONFIRMADA),
                cita(3L, 3L, "Dr. López", EstadoCita.ATENDIDA)));
        when(pagos.findAll()).thenReturn(List.of());

        ReporteResumen.PorMedico m = servicio.resumen(null, null).porMedico().get(0);

        assertEquals(3L, m.citas());
        assertEquals(2L, m.atendidas());
        assertEquals(0L, m.ingresosNetos());
    }

    @Test
    void losPagosDeCitasFueraDelPeriodoNoSuman() {
        when(citaService.listar(null, null, null, null)).thenReturn(List.of(
                cita(1L, 3L, "Dr. López", EstadoCita.ATENDIDA)));
        when(pagos.findAll()).thenReturn(List.of(pago(99L, 80000, null)));

        ReporteResumen r = servicio.resumen(null, null);

        assertEquals(0L, r.ingresosBrutos());
        assertEquals(0L, r.ingresosNetos());
    }

    @Test
    void unRangoDeFechasInvertidoDaReglaDeNegocio() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.resumen(LocalDate.of(2030, 2, 1), LocalDate.of(2030, 1, 1)));
        verify(citaService, never()).listar(null, null, null, null);
    }

    @Test
    void elResumenPasaLasFechasAlListadoDeCitas() {
        LocalDate desde = LocalDate.of(2030, 1, 1);
        LocalDate hasta = LocalDate.of(2030, 1, 31);
        when(citaService.listar(null, desde, hasta, null)).thenReturn(List.of());
        when(pagos.findAll()).thenReturn(List.of());

        ReporteResumen r = servicio.resumen(desde, hasta);

        assertEquals(desde, r.desde());
        assertEquals(hasta, r.hasta());
        assertEquals(0, r.totalCitas());
    }
}