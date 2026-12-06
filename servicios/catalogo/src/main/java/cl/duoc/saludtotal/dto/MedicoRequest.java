package cl.duoc.saludtotal.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MedicoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotNull(message = "La especialidad es obligatoria")
        Long especialidadId,

        @NotNull(message = "El valor de la consulta es obligatorio")
        @Min(value = 0, message = "El valor no puede ser negativo")
        Integer valorConsulta,

        @NotBlank(message = "La hora de inicio es obligatoria")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato de hora inválido (HH:mm)")
        String horaInicio,

        @NotBlank(message = "La hora de término es obligatoria")
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Formato de hora inválido (HH:mm)")
        String horaFin,

        @NotNull(message = "La duración es obligatoria")
        @Min(value = 5, message = "La duración mínima es 5 minutos")
        Integer duracionMinutos) {
}