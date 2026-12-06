package cl.duoc.saludtotal.dto;

import cl.duoc.saludtotal.model.MetodoPago;
import jakarta.validation.constraints.NotNull;

public record PagoRequest(@NotNull(message = "El método de pago es obligatorio") MetodoPago metodo) {}