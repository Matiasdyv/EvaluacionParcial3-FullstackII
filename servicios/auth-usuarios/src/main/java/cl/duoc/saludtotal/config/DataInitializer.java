package cl.duoc.saludtotal.config;

import cl.duoc.saludtotal.model.Rol;
import cl.duoc.saludtotal.model.Usuario;
import cl.duoc.saludtotal.repository.RolRepository;
import cl.duoc.saludtotal.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner cargarDatosIniciales(RolRepository roles, UsuarioRepository usuarios, PasswordEncoder encoder) {
        return args -> {
            if (roles.count() == 0) {
                roles.save(new Rol(null, "ADMIN"));
                roles.save(new Rol(null, "PACIENTE"));
            }
            if (!usuarios.existsByEmail("admin@duoc.cl")) {
                Usuario admin = new Usuario();
                admin.setRut("11111111-1");
                admin.setNombre("Administrador");
                admin.setEmail("admin@duoc.cl");
                admin.setFechaNacimiento(LocalDate.of(1990, 1, 1));
                admin.setPassword(encoder.encode("admin123"));
                admin.setRol(roles.findByNombre("ADMIN").orElseThrow());
                admin.setActivo(true);
                usuarios.save(admin);
            }
        };
    }
}