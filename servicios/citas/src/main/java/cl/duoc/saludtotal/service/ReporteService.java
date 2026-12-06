package cl.duoc.saludtotal.service;

import cl.duoc.saludtotal.dto.ReporteResumen;
import cl.duoc.saludtotal.exception.ReglaNegocioException;
import cl.duoc.saludtotal.model.Cita;
import cl.duoc.saludtotal.model.EstadoCita;
import cl.duoc.saludtotal.model.Pago;
import cl.duoc.saludtotal.repository.PagoRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private final CitaService citaService;
    private final PagoRepository pagos;

    public ReporteService(CitaService citaService, PagoRepository pagos) {
        this.citaService = citaService;
        this.pagos = pagos;
    }

    public ReporteResumen resumen(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ReglaNegocioException("La fecha 'desde' no puede ser posterior a 'hasta'.");
        }

        List<Cita> citas = citaService.listar(null, desde, hasta, null);

        // Pagos de las citas del periodo, por id de cita
        Set<Long> ids = citas.stream().map(Cita::getId).collect(Collectors.toSet());
        Map<Long, Pago> pagoPorCita = pagos.findAll().stream()
                .filter(p -> ids.contains(p.getCitaId()))
                .collect(Collectors.toMap(Pago::getCitaId, Function.identity()));

        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoCita e : EstadoCita.values()) {
            porEstado.put(e.name(), citas.stream().filter(c -> c.getEstado() == e).count());
        }

        long brutos = pagoPorCita.values().stream().mapToLong(Pago::getMonto).sum();
        long devueltos = pagoPorCita.values().stream()
                .mapToLong(p -> p.getMontoDevuelto() == null ? 0 : p.getMontoDevuelto()).sum();

        List<ReporteResumen.PorMedico> porMedico = citas.stream()
                .collect(Collectors.groupingBy(Cita::getMedicoId, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(lista -> {
                    Cita primera = lista.get(0);
                    long neto = lista.stream()
                            .map(c -> pagoPorCita.get(c.getId()))
                            .filter(Objects::nonNull)
                            .mapToLong(p -> p.getMonto() - (p.getMontoDevuelto() == null ? 0 : p.getMontoDevuelto()))
                            .sum();
                    long atendidas = lista.stream().filter(c -> c.getEstado() == EstadoCita.ATENDIDA).count();
                    return new ReporteResumen.PorMedico(primera.getMedicoId(), primera.getMedicoNombre(),
                            primera.getEspecialidad(), lista.size(), atendidas, neto);
                })
                .sorted(Comparator.comparingLong(ReporteResumen.PorMedico::ingresosNetos).reversed())
                .toList();

        return new ReporteResumen(desde, hasta, citas.size(), porEstado,
                brutos, devueltos, brutos - devueltos, porMedico);
    }
}