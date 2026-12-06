package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.UsuarioAdminRequest;
import cl.duoc.saludtotal.dto.UsuarioResponse;
import cl.duoc.saludtotal.exception.ConflictoException;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Usuario;
import cl.duoc.saludtotal.repository.RolRepository;
import cl.duoc.saludtotal.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.encoder = encoder;
    }

    public List<UsuarioResponse> listar() {
        return usuarios.findAll().stream().map(UsuarioResponse::de).toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    public UsuarioResponse crear(UsuarioAdminRequest req) {
        if (req.password() == null || req.password().isBlank()) {
            throw new ReglaNegocioException("La contraseña es obligatoria al crear un usuario.");
        }
        if (usuarios.existsByRut(req.rut())) throw new ConflictoException("Ya existe una cuenta con ese RUT.");
        if (usuarios.existsByEmail(req.email())) throw new ConflictoException("Ya existe una cuenta con ese correo.");

        Usuario u = new Usuario();
        copiar(u, req);
        u.setPassword(encoder.encode(req.password()));
        u.setActivo(true);
        return UsuarioResponse.de(usuarios.save(u));
    }

    public UsuarioResponse actualizar(Long id, UsuarioAdminRequest req) {
        Usuario u = buscar(id);
        usuarios.findByRut(req.rut()).filter(o -> !o.getId().equals(id))
                .ifPresent(o -> { throw new ConflictoException("Ya existe una cuenta con ese RUT."); });
        usuarios.findByEmail(req.email()).filter(o -> !o.getId().equals(id))
                .ifPresent(o -> { throw new ConflictoException("Ya existe una cuenta con ese correo."); });

        copiar(u, req);
        if (req.password() != null && !req.password().isBlank()) {
            u.setPassword(encoder.encode(req.password()));
        }
        return UsuarioResponse.de(usuarios.save(u));
    }

    public void darDeBaja(Long id, String emailQuienEjecuta) {
        Usuario u = buscar(id);
        if (u.getEmail().equalsIgnoreCase(emailQuienEjecuta)) {
            throw new ReglaNegocioException("No puedes dar de baja tu propia cuenta.");
        }
        u.setActivo(false);
        usuarios.save(u);
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + id));
    }

    private void copiar(Usuario u, UsuarioAdminRequest req) {
        u.setRut(req.rut());
        u.setNombre(req.nombre().trim());
        u.setApellidoPaterno(req.apellidoPaterno());
        u.setApellidoMaterno(req.apellidoMaterno());
        u.setEmail(req.email());
        u.setTelefono(req.telefono());
        u.setFechaNacimiento(req.fechaNacimiento());
        u.setRol(roles.findByNombre(req.rol()).orElseThrow(
                () -> new ReglaNegocioException("Rol inexistente: " + req.rol())));
    }
}