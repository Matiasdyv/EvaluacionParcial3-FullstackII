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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock EspecialidadRepository especialidades;
    @Mock MedicoRepository medicos;
    @InjectMocks CatalogoService servicio;

    private Medico medico(Long id) {
        Medico m = new Medico();
        m.setId(id);
        m.setNombre("Dr. Test");
        m.setActivo(true);
        return m;
    }

    private MedicoRequest peticion(Long especialidadId, String inicio, String fin) {
        return new MedicoRequest("  Dr. Test ", especialidadId, 30000, inicio, fin, 20);
    }

    // ---------- Especialidades ----------

    @Test
    void crearEspecialidadGuardaElNombreSinEspacios() {
        when(especialidades.existsByNombreIgnoreCase("Cardiología")).thenReturn(false);
        when(especialidades.save(any(Especialidad.class))).thenAnswer(i -> i.getArgument(0));

        Especialidad e = servicio.crearEspecialidad(new EspecialidadRequest("  Cardiología "));

        assertEquals("Cardiología", e.getNombre());
    }

    @Test
    void crearEspecialidadRepetidaDaConflicto() {
        when(especialidades.existsByNombreIgnoreCase("Pediatría")).thenReturn(true);

        assertThrows(ConflictoException.class,
                () -> servicio.crearEspecialidad(new EspecialidadRequest("Pediatría")));
        verify(especialidades, never()).save(any());
    }

    @Test
    void renombrarConElMismoNombreEnOtraMayusculaNoEsConflicto() {
        Especialidad existente = new Especialidad(1L, "Pediatría");
        when(especialidades.findById(1L)).thenReturn(Optional.of(existente));
        when(especialidades.save(existente)).thenReturn(existente);

        Especialidad e = servicio.actualizarEspecialidad(1L, new EspecialidadRequest("PEDIATRÍA"));

        assertEquals("PEDIATRÍA", e.getNombre());
    }

    @Test
    void actualizarConElNombreDeOtraEspecialidadDaConflicto() {
        when(especialidades.findById(1L)).thenReturn(Optional.of(new Especialidad(1L, "Pediatría")));
        when(especialidades.existsByNombreIgnoreCase("Cardiología")).thenReturn(true);

        assertThrows(ConflictoException.class,
                () -> servicio.actualizarEspecialidad(1L, new EspecialidadRequest("Cardiología")));
    }

    @Test
    void eliminarEspecialidadConMedicosActivosDaConflicto() {
        Especialidad e = new Especialidad(1L, "Pediatría");
        when(especialidades.findById(1L)).thenReturn(Optional.of(e));
        when(medicos.existsByEspecialidadIdAndActivoTrue(1L)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.eliminarEspecialidad(1L));
        verify(especialidades, never()).delete(any());
    }

    @Test
    void eliminarEspecialidadSinMedicosLaBorra() {
        Especialidad e = new Especialidad(2L, "Cardiología");
        when(especialidades.findById(2L)).thenReturn(Optional.of(e));
        when(medicos.existsByEspecialidadIdAndActivoTrue(2L)).thenReturn(false);

        servicio.eliminarEspecialidad(2L);

        verify(especialidades).delete(e);
    }

    // ---------- Médicos ----------

    @Test
    void obtenerUnMedicoInexistenteLanzaNoEncontrado() {
        when(medicos.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtenerMedico(99L));
    }

    @Test
    void crearMedicoConHorarioInvertidoDaReglaDeNegocio() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.crearMedico(peticion(1L, "17:00", "08:00")));
        verify(medicos, never()).save(any());
    }

    @Test
    void crearMedicoValidoQuedaActivoYConSuEspecialidad() {
        when(especialidades.findById(1L)).thenReturn(Optional.of(new Especialidad(1L, "Pediatría")));
        when(medicos.save(any(Medico.class))).thenAnswer(i -> i.getArgument(0));

        Medico m = servicio.crearMedico(peticion(1L, "08:00", "17:00"));

        assertEquals("Dr. Test", m.getNombre());
        assertEquals("Pediatría", m.getEspecialidad().getNombre());
        assertEquals(30000, m.getValorConsulta());
        assertTrue(m.isActivo());
    }

    @Test
    void crearMedicoConEspecialidadInexistenteLanzaNoEncontrado() {
        when(especialidades.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> servicio.crearMedico(peticion(99L, "08:00", "17:00")));
    }

    @Test
    void darDeBajaDesactivaAlMedicoSinBorrarlo() {
        Medico m = medico(5L);
        when(medicos.findById(5L)).thenReturn(Optional.of(m));

        servicio.darDeBajaMedico(5L);

        assertFalse(m.isActivo());
        verify(medicos).save(m);
        verify(medicos, never()).delete(any());
    }

    @Test
    void actualizarElValorDeLaConsultaGuardaElNuevoValor() {
        Medico m = medico(5L);
        when(medicos.findById(5L)).thenReturn(Optional.of(m));
        when(medicos.save(m)).thenReturn(m);

        assertEquals(45000, servicio.actualizarValorConsulta(5L, 45000).getValorConsulta());
    }

    @Test
    void listarMedicosSinFiltroUsaSoloLosActivos() {
        when(medicos.findByActivoTrue()).thenReturn(List.of(medico(1L), medico(2L)));

        assertEquals(2, servicio.listarMedicos(null).size());
        verify(medicos, never()).findByEspecialidadIdAndActivoTrue(any());
    }

    @Test
    void listarMedicosConFiltroUsaLaEspecialidad() {
        when(medicos.findByEspecialidadIdAndActivoTrue(3L)).thenReturn(List.of(medico(7L)));

        assertEquals(1, servicio.listarMedicos(3L).size());
        verify(medicos, never()).findByActivoTrue();
    }
}