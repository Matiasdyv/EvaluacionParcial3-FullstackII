package cl.duoc.saludtotal.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ReporteResumen(
        LocalDate desde,
        LocalDate hasta,
        int totalCitas,
        Map<String, Long> citasPorEstado,
        long ingresosBrutos,
        long devoluciones,
        long ingresosNetos,
        List<PorMedico> porMedico
) {
    public record PorMedico(Long medicoId, String medico, String especialidad,
                            long citas, long atendidas, long ingresosNetos) {}
}