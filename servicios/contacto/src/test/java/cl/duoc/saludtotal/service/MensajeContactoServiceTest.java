package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.MensajeContactoRequest;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.model.EstadoMensaje;
import cl.duoc.saludtotal.model.MensajeContacto;
import cl.duoc.saludtotal.repository.MensajeContactoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MensajeContactoServiceTest {

    @Mock MensajeContactoRepository repo;
    @InjectMocks MensajeContactoService servicio;

    private MensajeContacto mensaje(Long id, EstadoMensaje estado) {
        MensajeContacto m = new MensajeContacto();
        m.setId(id);
        m.setNombre("Ana");
        m.setEmail("ana@mail.com");
        m.setMensaje("Hola");
        m.setEstado(estado);
        return m;
    }

    @Test
    void crearGuardaElMensajeSinEspaciosYComoPendiente() {
        when(repo.save(any(MensajeContacto.class))).thenAnswer(i -> i.getArgument(0));

        MensajeContacto m = servicio.crear(
                new MensajeContactoRequest("  Ana ", "ana@mail.com", "912345678", "Consulta", "  Hola, necesito ayuda  "));

        assertEquals("Ana", m.getNombre());
        assertEquals("Hola, necesito ayuda", m.getMensaje());
        assertEquals(EstadoMensaje.PENDIENTE, m.getEstado());
    }

    @Test
    void listarSinFiltroDevuelveTodosLosMensajes() {
        when(repo.findAll(any(Sort.class))).thenReturn(List.of(
                mensaje(1L, EstadoMensaje.PENDIENTE), mensaje(2L, EstadoMensaje.RESPONDIDO)));

        assertEquals(2, servicio.listar(null).size());
    }

    @Test
    void listarConFiltroDevuelveSoloLosDeEseEstado() {
        when(repo.findAll(any(Sort.class))).thenReturn(List.of(
                mensaje(1L, EstadoMensaje.PENDIENTE), mensaje(2L, EstadoMensaje.RESPONDIDO)));

        List<MensajeContacto> r = servicio.listar(EstadoMensaje.PENDIENTE);

        assertEquals(1, r.size());
        assertEquals(1L, r.get(0).getId());
    }

    @Test
    void obtenerUnMensajeInexistenteLanzaNoEncontrado() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(99L));
    }

    @Test
    void marcarRespondidoCambiaElEstado() {
        MensajeContacto m = mensaje(1L, EstadoMensaje.PENDIENTE);
        when(repo.findById(1L)).thenReturn(Optional.of(m));
        when(repo.save(m)).thenReturn(m);

        assertEquals(EstadoMensaje.RESPONDIDO, servicio.marcarRespondido(1L).getEstado());
    }

    @Test
    void eliminarUnMensajeExistenteLoBorra() {
        MensajeContacto m = mensaje(1L, EstadoMensaje.PENDIENTE);
        when(repo.findById(1L)).thenReturn(Optional.of(m));

        servicio.eliminar(1L);

        verify(repo).delete(m);
    }

    @Test
    void eliminarUnMensajeInexistenteLanzaNoEncontradoYNoBorraNada() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.eliminar(99L));
        verify(repo, never()).delete(any());
    }
}