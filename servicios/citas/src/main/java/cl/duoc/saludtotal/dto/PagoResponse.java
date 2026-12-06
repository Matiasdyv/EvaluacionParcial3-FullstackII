package cl.duoc.saludtotal.dto;

import cl.duoc.saludtotal.model.EstadoPago;
import cl.duoc.saludtotal.model.MetodoPago;
import cl.duoc.saludtotal.model.Pago;

import java.time.LocalDateTime;

public record PagoResponse(
        Long id, Long citaId, Integer monto, MetodoPago metodo, EstadoPago estado,
        String numeroBoleta, LocalDateTime fechaPago, Integer montoDevuelto, LocalDateTime fechaDevolucion
) {
    public static PagoResponse de(Pago p) {
        return new PagoResponse(p.getId(), p.getCitaId(), p.getMonto(), p.getMetodo(), p.getEstado(),
                p.getNumeroBoleta(), p.getFechaPago(), p.getMontoDevuelto(), p.getFechaDevolucion());
    }
}