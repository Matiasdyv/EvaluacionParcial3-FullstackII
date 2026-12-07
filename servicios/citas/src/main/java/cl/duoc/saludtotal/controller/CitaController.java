package cl.duoc.saludtotal.controller;

import cl.duoc.saludtotal.dto.CitaRequest;
import cl.duoc.saludtotal.dto.CitaResponse;
import cl.duoc.saludtotal.dto.EstadoCitaRequest;
import cl.duoc.saludtotal.model.EstadoCita;
import cl.duoc.saludtotal.security.UsuarioToken;
import cl.duoc.saludtotal.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Citas médicas")
@RestController
@RequestMapping("/api/v1/citas")
public class CitaController {

    private final CitaService servicio;

    public CitaController(CitaService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Agendar una cita para el usuario autenticado")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse agendar(@Valid @RequestBody CitaRequest req, Authentication auth) {
        return servicio.aRespuesta(servicio.agendar(UsuarioToken.de(auth), req));
    }

    @Operation(summary = "Listar todas las citas con filtros opcionales (ADMIN)")
    @GetMapping
    public List<CitaResponse> listar(
            @RequestParam(required = false) EstadoCita estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long medicoId) {
        return servicio.listar(estado, desde, hasta, medicoId).stream().map(servicio::aRespuesta).toList();
    }

    @Operation(summary = "Listar las citas del usuario autenticado")
    @GetMapping("/mias")
    public List<CitaResponse> misCitas(Authentication auth) {
        return servicio.listarDelPaciente(UsuarioToken.de(auth)).stream().map(servicio::aRespuesta).toList();
    }

    @Operation(summary = "Obtener una cita (propia, o cualquiera si es ADMIN)")
    @GetMapping("/{id}")
    public CitaResponse obtener(@PathVariable Long id, Authentication auth) {
        return servicio.aRespuesta(servicio.obtener(id, UsuarioToken.de(auth)));
    }

    @Operation(summary = "Cambiar el estado de una cita (ADMIN)")
    @PutMapping("/{id}/estado")
    public CitaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoCitaRequest req) {
        return servicio.aRespuesta(servicio.cambiarEstado(id, req.estado()));
    }

    @Operation(summary = "Confirmar una cita propia")
    @PutMapping("/{id}/confirmar")
    public CitaResponse confirmar(@PathVariable Long id, Authentication auth) {
        return servicio.aRespuesta(servicio.confirmarPropia(id, UsuarioToken.de(auth)));
    }

    @Operation(summary = "Cancelar una cita propia")
    @PutMapping("/{id}/cancelar")
    public CitaResponse cancelar(@PathVariable Long id, Authentication auth) {
        return servicio.aRespuesta(servicio.cancelarPropia(id, UsuarioToken.de(auth)));
    }

    @Operation(summary = "Eliminar una cita cancelada o inasistida (ADMIN)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}