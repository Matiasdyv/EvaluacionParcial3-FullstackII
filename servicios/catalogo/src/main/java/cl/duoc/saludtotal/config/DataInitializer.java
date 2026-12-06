package cl.duoc.saludtotal.config;

import cl.duoc.saludtotal.model.Especialidad;
import cl.duoc.saludtotal.model.Medico;
import cl.duoc.saludtotal.repository.EspecialidadRepository;
import cl.duoc.saludtotal.repository.MedicoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataInitializer {

    private record MedicoInicial(String especialidad, String nombre, String horaInicio, String horaFin, int duracion, int valor) {}

    private static final List<MedicoInicial> MEDICOS = List.of(
            new MedicoInicial("Medicina General", "Dra. María Pérez", "08:00", "17:00", 20, 25000),
            new MedicoInicial("Pediatría", "Dr. Juan López", "09:00", "18:00", 25, 30000),
            new MedicoInicial("Ginecología", "Dra. Ana González", "08:00", "16:00", 30, 35000),
            new MedicoInicial("Traumatología", "Dr. Carlos Soto", "10:00", "19:00", 25, 40000),
            new MedicoInicial("Dermatología", "Dra. Elena Rojas", "09:00", "17:00", 20, 32000)
    );

    @Bean
    CommandLineRunner cargarDatosIniciales(EspecialidadRepository especialidades, MedicoRepository medicos) {
        return args -> {
            if (especialidades.count() == 0) {
                for (MedicoInicial mi : MEDICOS) {
                    Especialidad e = especialidades.save(new Especialidad(null, mi.especialidad()));
                    Medico m = new Medico();
                    m.setNombre(mi.nombre());
                    m.setEspecialidad(e);
                    m.setHoraInicio(mi.horaInicio());
                    m.setHoraFin(mi.horaFin());
                    m.setDuracionMinutos(mi.duracion());
                    m.setValorConsulta(mi.valor());
                    m.setActivo(true);
                    medicos.save(m);
                }
            }
        };
    }
}