package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.client.CatalogoClient;
import cl.duoc.saludtotal.dto.CitaRequest;
import cl.duoc.saludtotal.dto.CitaResponse;
import cl.duoc.saludtotal.dto.MedicoCatalogo;
import cl.duoc.saludtotal.exception.ConflictoException;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Cita;
import cl.duoc.saludtotal.model.EstadoCita;
import cl.duoc.saludtotal.model.EstadoPago;
import cl.duoc.saludtotal.model.Pago;
import cl.duoc.saludtotal.repository.CitaRepository;
import cl.duoc.saludtotal.repository.PagoRepository;
import cl.duoc.saludtotal.security.UsuarioToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    @Mock CitaRepository citas;
    @Mock CatalogoClient catalogo;
    @Mock PagoRepository pagos;
    @InjectMocks CitaService servicio;

    private static final LocalDate FECHA = LocalDate.of(2030, 1, 15);
    private final UsuarioToken paciente = new UsuarioToken(7L, "ana@mail.com", "Ana", false);
    private final UsuarioToken admin = new UsuarioToken(1L, "admin@duoc.cl", "Admin", true);

    private MedicoCatalogo medico(boolean activo) {
        return new MedicoCatalogo(3L, "Dr. López", 30000,
                new MedicoCatalogo.EspecialidadCatalogo(2L, "Pediatría"), "09:00", "18:00", 25, activo);
    }

    private Cita cita(Long id, Long pacienteId, EstadoCita estado) {
        Cita c = new Cita();
        c.setId(id);
        c.setPacienteId(pacienteId);
        c.setPacienteNombre("Ana");
        c.setPacienteEmail("ana@mail.com");
        c.setMedicoId(3L);
        c.setMedicoNombre("Dr. López");
        c.setEspecialidad("Pediatría");
        c.setValorConsulta(30000);
        c.setFecha(FECHA);
        c.setHora(LocalTime.of(10, 0));
        c.setEstado(estado);
        return c;
    }

    private CitaRequest peticion(LocalTime hora) {
        return new CitaRequest(3L, FECHA, hora, "Control");
    }

    // ---------- Agendar ----------

    @Test
    void agendarGuardaLaCitaConLosDatosDelPacienteYDelMedico() {
        when(catalogo.obtenerMedico(3L)).thenReturn(medico(true));
        when(citas.existsByMedicoIdAndFechaAndHoraAndEstadoNot(3L, FECHA, LocalTime.of(10, 0), EstadoCita.CANCELADA))
                .thenReturn(false);
        when(citas.save(any(Cita.class))).thenAnswer(i -> i.getArgument(0));

        Cita c = servicio.agendar(paciente, peticion(LocalTime.of(10, 0)));

        assertEquals(EstadoCita.SOLICITADA, c.getEstado());
        assertEquals(7L, c.getPacienteId());
        assertEquals("Ana", c.getPacienteNombre());
        assertEquals("Dr. López", c.getMedicoNombre());
        assertEquals("Pediatría", c.getEspecialidad());
        assertEquals(30000, c.getValorConsulta());
    }

    @Test
    void agendarConUnMedicoInactivoDaReglaDeNegocio() {
        when(catalogo.obtenerMedico(3L)).thenReturn(medico(false));

        assertThrows(ReglaNegocioException.class, () -> servicio.agendar(paciente, peticion(LocalTime.of(10, 0))));
        verify(citas, never()).save(any());
    }

    @Test
    void agendarAntesDelHorarioDelMedicoDaReglaDeNegocio() {
        when(catalogo.obtenerMedico(3L)).thenReturn(medico(true));

        assertThrows(ReglaNegocioException.class, () -> servicio.agendar(paciente, peticion(LocalTime.of(8, 0))));
    }

    @Test
    void agendarJustoALaHoraDeTerminoDaReglaDeNegocio() {
        when(catalogo.obtenerMedico(3L)).thenReturn(medico(true));

        assertThrows(ReglaNegocioException.class, () -> servicio.agendar(paciente, peticion(LocalTime.of(18, 0))));
    }

    @Test
    void agendarEnUnHorarioOcupadoDaConflicto() {
        when(catalogo.obtenerMedico(3L)).thenReturn(medico(true));
        when(citas.existsByMedicoIdAndFechaAndHoraAndEstadoNot(3L, FECHA, LocalTime.of(10, 0), EstadoCita.CANCELADA))
                .thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.agendar(paciente, peticion(LocalTime.of(10, 0))));
        verify(citas, never()).save(any());
    }

    @Test
    void agendarConUnMedicoInexistenteSeRechaza() {
        when(catalogo.obtenerMedico(3L)).thenThrow(new RecursoNoEncontradoException("Médico no encontrado: 3"));

        assertThrows(RecursoNoEncontradoException.class,
                () -> servicio.agendar(paciente, peticion(LocalTime.of(10, 0))));
    }

    // ---------- Confirmar y cancelar ----------

    @Test
    void confirmarUnaCitaPropiaSolicitadaLaDejaConfirmada() {
        Cita c = cita(10L, 7L, EstadoCita.SOLICITADA);
        when(citas.findById(10L)).thenReturn(Optional.of(c));
        when(citas.save(c)).thenReturn(c);

        assertEquals(EstadoCita.CONFIRMADA, servicio.confirmarPropia(10L, paciente).getEstado());
    }

    @Test
    void confirmarUnaCitaQueNoEstaSolicitadaDaReglaDeNegocio() {
        when(citas.findById(10L)).thenReturn(Optional.of(cita(10L, 7L, EstadoCita.CONFIRMADA)));

        assertThrows(ReglaNegocioException.class, () -> servicio.confirmarPropia(10L, paciente));
    }

    @Test
    void confirmarUnaCitaDeOtroPacienteDaNoEncontrado() {
        when(citas.findById(10L)).thenReturn(Optional.of(cita(10L, 99L, EstadoCita.SOLICITADA)));

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.confirmarPropia(10L, paciente));
    }

    @Test
    void cancelarUnaCitaPropiaSinPagoLaDejaCancelada() {
        Cita c = cita(10L, 7L, EstadoCita.CONFIRMADA);
        when(citas.findById(10L)).thenReturn(Optional.of(c));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.empty());
        when(citas.save(c)).thenReturn(c);

        assertEquals(EstadoCita.CANCELADA, servicio.cancelarPropia(10L, paciente).getEstado());
    }

    @Test
    void cancelarUnaCitaPagadaExigePedirLaDevolucion() {
        Pago pago = new Pago();
        pago.setEstado(EstadoPago.PAGADO);
        when(citas.findById(10L)).thenReturn(Optional.of(cita(10L, 7L, EstadoCita.CONFIRMADA)));
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(pago));

        assertThrows(ReglaNegocioException.class, () -> servicio.cancelarPropia(10L, paciente));
        verify(citas, never()).save(any());
    }

    @Test
    void cancelarUnaCitaYaAtendidaDaReglaDeNegocio() {
        when(citas.findById(10L)).thenReturn(Optional.of(cita(10L, 7L, EstadoCita.ATENDIDA)));

        assertThrows(ReglaNegocioException.class, () -> servicio.cancelarPropia(10L, paciente));
    }

    // ---------- Eliminar, listar y obtener ----------

    @Test
    void eliminarUnaCitaQueNoEstaCanceladaNiInasistidaDaReglaDeNegocio() {
        when(citas.findById(10L)).thenReturn(Optional.of(cita(10L, 7L, EstadoCita.SOLICITADA)));

        assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(10L));
        verify(citas, never()).delete(any());
    }

    @Test
    void eliminarUnaCitaCanceladaLaBorra() {
        Cita c = cita(10L, 7L, EstadoCita.CANCELADA);
        when(citas.findById(10L)).thenReturn(Optional.of(c));

        servicio.eliminar(10L);

        verify(citas).delete(c);
    }

    @Test
    void listarFiltraPorEstadoYPorRangoDeFechas() {
        Cita a = cita(1L, 7L, EstadoCita.CONFIRMADA);
        a.setFecha(LocalDate.of(2030, 1, 10));
        Cita b = cita(2L, 7L, EstadoCita.CONFIRMADA);
        b.setFecha(LocalDate.of(2030, 1, 20));
        Cita c = cita(3L, 7L, EstadoCita.CANCELADA);
        c.setFecha(LocalDate.of(2030, 1, 20));
        when(citas.findAll()).thenReturn(List.of(a, b, c));

        List<Cita> r = servicio.listar(EstadoCita.CONFIRMADA, LocalDate.of(2030, 1, 15), LocalDate.of(2030, 1, 31), null);

        assertEquals(1, r.size());
        assertEquals(2L, r.get(0).getId());
    }

    @Test
    void unAdministradorPuedeVerLaCitaDeCualquierPaciente() {
        Cita c = cita(10L, 99L, EstadoCita.SOLICITADA);
        when(citas.findById(10L)).thenReturn(Optional.of(c));

        assertSame(c, servicio.obtener(10L, admin));
    }

    @Test
    void unPacienteNoPuedeVerLaCitaDeOtro() {
        when(citas.findById(10L)).thenReturn(Optional.of(cita(10L, 99L, EstadoCita.SOLICITADA)));

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(10L, paciente));
    }

    @Test
    void laRespuestaIncluyeElEstadoDelPago() {
        Pago pago = new Pago();
        pago.setEstado(EstadoPago.DEVUELTO);
        when(pagos.findByCitaId(10L)).thenReturn(Optional.of(pago));

        CitaResponse r = servicio.aRespuesta(cita(10L, 7L, EstadoCita.CANCELADA));

        assertEquals("DEVUELTO", r.estadoPago());
    }
}