package cl.duoc.saludtotal.controller;

import cl.duoc.saludtotal.dto.ReporteResumen;
import cl.duoc.saludtotal.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Tag(name = "Reportes")
@RestController
@RequestMapping("/api/v1/reportes")
public class ReporteController {

    private final ReporteService servicio;

    public ReporteController(ReporteService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Resumen de citas e ingresos por estado y por médico (ADMIN)")
    @GetMapping("/resumen")
    public ReporteResumen resumen(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return servicio.resumen(desde, hasta);
    }
}