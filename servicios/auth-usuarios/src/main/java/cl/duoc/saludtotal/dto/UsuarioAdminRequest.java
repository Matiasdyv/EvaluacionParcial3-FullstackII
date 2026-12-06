package cl.duoc.saludtotal.dto;

import cl.duoc.saludtotal.validation.RutValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UsuarioAdminRequest(
        @NotBlank(message = "El RUT es obligatorio")
        @Pattern(regexp = "^\\d{7,8}-[\\dkK]$", message = "RUT inválido (ej: 12345678-5)")
        @RutValido String rut,
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
        @Size(max = 100) String apellidoPaterno,
        @Size(max = 100) String apellidoMaterno,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo inválido") @Size(max = 100) String email,
        @Pattern(regexp = "^(\\+?56)?\\s?9\\d{8}$", message = "Teléfono inválido") String telefono,
        @Past(message = "La fecha de nacimiento debe ser pasada") LocalDate fechaNacimiento,
        @NotBlank(message = "El rol es obligatorio")
        @Pattern(regexp = "^(ADMIN|PACIENTE)$", message = "El rol debe ser ADMIN o PACIENTE") String rol,
        @Size(min = 6, max = 60, message = "La contraseña debe tener entre 6 y 60 caracteres") String password
) {}