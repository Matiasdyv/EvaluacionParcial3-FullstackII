package cl.duoc.saludtotal.dto;

import cl.duoc.saludtotal.model.Usuario;

import java.time.LocalDate;

public record UsuarioResponse(
        Long id, String rut, String nombre, String apellidoPaterno, String apellidoMaterno,
        String email, String telefono, LocalDate fechaNacimiento, String rol, boolean activo
) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getRut(), u.getNombre(), u.getApellidoPaterno(),
                u.getApellidoMaterno(), u.getEmail(), u.getTelefono(), u.getFechaNacimiento(),
                u.getRol().getNombre(), u.isActivo());
    }
}