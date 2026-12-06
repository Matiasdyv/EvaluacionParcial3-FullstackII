package cl.duoc.saludtotal.dto;

public record MedicoCatalogo(
        Long id, String nombre, Integer valorConsulta, EspecialidadCatalogo especialidad,
        String horaInicio, String horaFin, Integer duracionMinutos, boolean activo
) {
    public record EspecialidadCatalogo(Long id, String nombre) {}
}