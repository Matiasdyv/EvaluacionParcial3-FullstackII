package cl.duoc.saludtotal.dto;

import cl.duoc.saludtotal.model.Cita;
import cl.duoc.saludtotal.model.EstadoCita;

import java.time.LocalDate;
import java.time.LocalTime;

public record CitaResponse(
        Long id, Long pacienteId, String paciente,
        Long medicoId, String medico, String especialidad, Integer valorConsulta,
        LocalDate fecha, LocalTime hora, String observaciones, EstadoCita estado,
        String estadoPago
) {
    /** "estadoPago" es PAGADO, DEVUELTO o null si la cita aún no se paga. */
    public static CitaResponse de(Cita c, String estadoPago) {
        return new CitaResponse(
                c.getId(), c.getPacienteId(), c.getPacienteNombre(),
                c.getMedicoId(), c.getMedicoNombre(), c.getEspecialidad(), c.getValorConsulta(),
                c.getFecha(), c.getHora(), c.getObservaciones(), c.getEstado(), estadoPago);
    }
}