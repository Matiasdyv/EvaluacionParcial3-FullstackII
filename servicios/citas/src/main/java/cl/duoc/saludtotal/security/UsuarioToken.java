package cl.duoc.saludtotal.security;

import cl.duoc.saludtotal.exception.ReglaNegocioException;
import io.jsonwebtoken.Claims;
import org.springframework.security.core.Authentication;

/** Datos del usuario que hace la petición, leídos de su token JWT. */
public record UsuarioToken(Long id, String email, String nombre, boolean admin) {

    public static UsuarioToken de(Authentication auth) {
        Claims c = (Claims) auth.getDetails();
        Number uid = (Number) c.get("uid");
        if (uid == null) {
            throw new ReglaNegocioException("Tu sesión es antigua. Inicia sesión de nuevo.");
        }
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return new UsuarioToken(uid.longValue(), auth.getName(), (String) c.get("nombre"), admin);
    }
}