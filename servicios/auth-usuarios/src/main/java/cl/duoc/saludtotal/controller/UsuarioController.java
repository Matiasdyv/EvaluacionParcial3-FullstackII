package cl.duoc.saludtotal.controller;

import cl.duoc.saludtotal.dto.UsuarioAdminRequest;
import cl.duoc.saludtotal.dto.UsuarioResponse;
import cl.duoc.saludtotal.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Listar usuarios (ADMIN)")
    @GetMapping
    public List<UsuarioResponse> listar() {
        return servicio.listar();
    }

    @Operation(summary = "Obtener un usuario por id (ADMIN)")
    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @Operation(summary = "Crear un usuario con el rol indicado (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioAdminRequest req) {
        return servicio.crear(req);
    }

    @Operation(summary = "Modificar un usuario (ADMIN). La contraseña es opcional")
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioAdminRequest req) {
        return servicio.actualizar(id, req);
    }

    @Operation(summary = "Dar de baja a un usuario (ADMIN)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable Long id, Authentication auth) {
        servicio.darDeBaja(id, auth.getName());
    }
}