package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.UsuarioAdminRequest;
import cl.duoc.saludtotal.dto.UsuarioResponse;
import cl.duoc.saludtotal.exception.ConflictoException;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Rol;
import cl.duoc.saludtotal.model.Usuario;
import cl.duoc.saludtotal.repository.RolRepository;
import cl.duoc.saludtotal.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarios;
    @Mock RolRepository roles;
    @Mock PasswordEncoder encoder;
    @InjectMocks UsuarioService servicio;

    private Usuario usuario(Long id, String email, String rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setRut("12345678-5");
        u.setNombre("Ana");
        u.setEmail(email);
        u.setPassword("VIEJO");
        u.setRol(new Rol(1L, rol));
        u.setActivo(true);
        return u;
    }

    private UsuarioAdminRequest peticion(String password) {
        return new UsuarioAdminRequest("12345678-5", "  Ana ", "Soto", "Rojas", "ana@mail.com",
                "912345678", null, "PACIENTE", password);
    }

    // ---------- Crear ----------

    @Test
    void crearSinContrasenaDaReglaDeNegocio() {
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(peticion(null)));
        verify(usuarios, never()).save(any());
    }

    @Test
    void crearConUnRutYaRegistradoDaConflicto() {
        when(usuarios.existsByRut("12345678-5")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.crear(peticion("clave123")));
        verify(usuarios, never()).save(any());
    }

    @Test
    void crearConUnCorreoYaRegistradoDaConflicto() {
        when(usuarios.existsByRut("12345678-5")).thenReturn(false);
        when(usuarios.existsByEmail("ana@mail.com")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.crear(peticion("clave123")));
    }

    @Test
    void crearUsuarioCifraLaContrasenaYQuedaActivo() {
        when(usuarios.existsByRut("12345678-5")).thenReturn(false);
        when(usuarios.existsByEmail("ana@mail.com")).thenReturn(false);
        when(roles.findByNombre("PACIENTE")).thenReturn(Optional.of(new Rol(2L, "PACIENTE")));
        when(encoder.encode("clave123")).thenReturn("HASH");
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        UsuarioResponse r = servicio.crear(peticion("clave123"));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        assertEquals("HASH", guardado.getValue().getPassword());
        assertEquals("Ana", r.nombre());
        assertEquals("PACIENTE", r.rol());
        assertTrue(r.activo());
    }

    @Test
    void crearConUnRolInexistenteDaReglaDeNegocio() {
        when(usuarios.existsByRut("12345678-5")).thenReturn(false);
        when(usuarios.existsByEmail("ana@mail.com")).thenReturn(false);
        when(roles.findByNombre("PACIENTE")).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> servicio.crear(peticion("clave123")));
    }

    // ---------- Actualizar ----------

    @Test
    void actualizarConElRutDeOtroUsuarioDaConflicto() {
        Usuario u = usuario(1L, "ana@mail.com", "PACIENTE");
        Usuario otro = usuario(2L, "otro@mail.com", "PACIENTE");
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(usuarios.findByRut("12345678-5")).thenReturn(Optional.of(otro));

        assertThrows(ConflictoException.class, () -> servicio.actualizar(1L, peticion(null)));
    }

    @Test
    void actualizarSinContrasenaConservaLaAnterior() {
        Usuario u = usuario(1L, "ana@mail.com", "PACIENTE");
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(usuarios.findByRut("12345678-5")).thenReturn(Optional.of(u));
        when(usuarios.findByEmail("ana@mail.com")).thenReturn(Optional.of(u));
        when(roles.findByNombre("PACIENTE")).thenReturn(Optional.of(new Rol(2L, "PACIENTE")));
        when(usuarios.save(u)).thenReturn(u);

        servicio.actualizar(1L, peticion(null));

        assertEquals("VIEJO", u.getPassword());
        assertEquals("Ana", u.getNombre());
        verifyNoInteractions(encoder);
    }

    @Test
    void actualizarConUnaContrasenaNuevaLaCifra() {
        Usuario u = usuario(1L, "ana@mail.com", "PACIENTE");
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(usuarios.findByRut("12345678-5")).thenReturn(Optional.empty());
        when(usuarios.findByEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(roles.findByNombre("PACIENTE")).thenReturn(Optional.of(new Rol(2L, "PACIENTE")));
        when(encoder.encode("nueva123")).thenReturn("HASH2");
        when(usuarios.save(u)).thenReturn(u);

        servicio.actualizar(1L, peticion("nueva123"));

        assertEquals("HASH2", u.getPassword());
    }

    // ---------- Dar de baja, obtener y listar ----------

    @Test
    void unAdministradorNoPuedeDarseDeBajaASiMismo() {
        Usuario admin = usuario(1L, "admin@duoc.cl", "ADMIN");
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(ReglaNegocioException.class, () -> servicio.darDeBaja(1L, "ADMIN@duoc.cl"));
        assertTrue(admin.isActivo());
        verify(usuarios, never()).save(any());
    }

    @Test
    void darDeBajaDejaAlUsuarioInactivo() {
        Usuario u = usuario(2L, "ana@mail.com", "PACIENTE");
        when(usuarios.findById(2L)).thenReturn(Optional.of(u));

        servicio.darDeBaja(2L, "admin@duoc.cl");

        assertFalse(u.isActivo());
        verify(usuarios).save(u);
    }

    @Test
    void obtenerUnUsuarioInexistenteLanzaNoEncontrado() {
        when(usuarios.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(99L));
    }

    @Test
    void listarDevuelveUnaRespuestaPorUsuarioSinExponerLaContrasena() {
        when(usuarios.findAll()).thenReturn(List.of(
                usuario(1L, "admin@duoc.cl", "ADMIN"), usuario(2L, "ana@mail.com", "PACIENTE")));

        List<UsuarioResponse> lista = servicio.listar();

        assertEquals(2, lista.size());
        assertEquals("ADMIN", lista.get(0).rol());
        assertEquals("ana@mail.com", lista.get(1).email());
    }
}