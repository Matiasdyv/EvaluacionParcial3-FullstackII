package cl.duoc.saludtotal.controller;

import cl.duoc.saludtotal.dto.EspecialidadRequest;
import cl.duoc.saludtotal.dto.MedicoRequest;
import cl.duoc.saludtotal.dto.ValorConsultaRequest;
import cl.duoc.saludtotal.model.Especialidad;
import cl.duoc.saludtotal.model.Medico;
import cl.duoc.saludtotal.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Catálogo: especialidades y médicos")
@RestController
@RequestMapping("/api/v1")
public class CatalogoController {

    private final CatalogoService servicio;

    public CatalogoController(CatalogoService servicio) {
        this.servicio = servicio;
    }

    // ---------- Especialidades ----------

    @Operation(summary = "Listar las especialidades")
    @GetMapping("/especialidades")
    public List<Especialidad> especialidades() {
        return servicio.listarEspecialidades();
    }

    @Operation(summary = "Obtener una especialidad por id")
    @GetMapping("/especialidades/{id}")
    public Especialidad especialidad(@PathVariable Long id) {
        return servicio.obtenerEspecialidad(id);
    }

    @Operation(summary = "Crear una especialidad (ADMIN)")
    @PostMapping("/especialidades")
    @ResponseStatus(HttpStatus.CREATED)
    public Especialidad crearEspecialidad(@Valid @RequestBody EspecialidadRequest req) {
        return servicio.crearEspecialidad(req);
    }

    @Operation(summary = "Modificar una especialidad (ADMIN)")
    @PutMapping("/especialidades/{id}")
    public Especialidad actualizarEspecialidad(@PathVariable Long id, @Valid @RequestBody EspecialidadRequest req) {
        return servicio.actualizarEspecialidad(id, req);
    }

    @Operation(summary = "Eliminar una especialidad sin médicos activos (ADMIN)")
    @DeleteMapping("/especialidades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarEspecialidad(@PathVariable Long id) {
        servicio.eliminarEspecialidad(id);
    }

    // ---------- Médicos ----------

    @Operation(summary = "Listar médicos activos (filtro opcional por especialidad)")
    @GetMapping("/medicos")
    public List<Medico> medicos(@RequestParam(required = false) Long especialidadId) {
        return servicio.listarMedicos(especialidadId);
    }

    @Operation(summary = "Obtener un médico por id")
    @GetMapping("/medicos/{id}")
    public Medico medico(@PathVariable Long id) {
        return servicio.obtenerMedico(id);
    }

    @Operation(summary = "Crear un médico (ADMIN)")
    @PostMapping("/medicos")
    @ResponseStatus(HttpStatus.CREATED)
    public Medico crearMedico(@Valid @RequestBody MedicoRequest req) {
        return servicio.crearMedico(req);
    }

    @Operation(summary = "Modificar un médico (ADMIN)")
    @PutMapping("/medicos/{id}")
    public Medico actualizarMedico(@PathVariable Long id, @Valid @RequestBody MedicoRequest req) {
        return servicio.actualizarMedico(id, req);
    }

    @Operation(summary = "Dar de baja a un médico (ADMIN)")
    @DeleteMapping("/medicos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBajaMedico(@PathVariable Long id) {
        servicio.darDeBajaMedico(id);
    }

    @Operation(summary = "Actualizar el valor de la consulta de un médico (ADMIN)")
    @PutMapping("/medicos/{id}/valor-consulta")
    public Medico actualizarValor(@PathVariable Long id, @Valid @RequestBody ValorConsultaRequest req) {
        return servicio.actualizarValorConsulta(id, req.valorConsulta());
    }
}