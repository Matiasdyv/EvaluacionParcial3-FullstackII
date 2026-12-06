package cl.duoc.saludtotal.controller;

import cl.duoc.saludtotal.dto.PagoRequest;
import cl.duoc.saludtotal.dto.PagoResponse;
import cl.duoc.saludtotal.security.UsuarioToken;
import cl.duoc.saludtotal.service.PagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Pagos y devoluciones")
@RestController
@RequestMapping("/api/v1")
public class PagoController {

    private final PagoService servicio;

    public PagoController(PagoService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Pagar una cita y emitir la boleta")
    @PostMapping("/citas/{id}/pago")
    @ResponseStatus(HttpStatus.CREATED)
    public PagoResponse pagar(@PathVariable Long id, @Valid @RequestBody PagoRequest req, Authentication auth) {
        return PagoResponse.de(servicio.pagar(id, req.metodo(), UsuarioToken.de(auth)));
    }

    @Operation(summary = "Ver la boleta de una cita pagada")
    @GetMapping("/citas/{id}/boleta")
    public PagoResponse boleta(@PathVariable Long id, Authentication auth) {
        return PagoResponse.de(servicio.boleta(id, UsuarioToken.de(auth)));
    }

    @Operation(summary = "Anular la cita y devolver el pago (100% con 24 h o más de anticipación, 50% si no)")
    @PostMapping("/citas/{id}/devolucion")
    public PagoResponse devolver(@PathVariable Long id, Authentication auth) {
        return PagoResponse.de(servicio.devolver(id, UsuarioToken.de(auth)));
    }

    @Operation(summary = "Listar todos los pagos, reporte de ventas (ADMIN)")
    @GetMapping("/pagos")
    public List<PagoResponse> listar() {
        return servicio.listar().stream().map(PagoResponse::de).toList();
    }
}