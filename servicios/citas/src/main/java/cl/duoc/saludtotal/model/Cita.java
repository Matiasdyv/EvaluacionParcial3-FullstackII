package cl.duoc.saludtotal.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "cita")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Datos del paciente (vienen del token JWT)
    @Column(nullable = false)
    private Long pacienteId;
    @Column(nullable = false, length = 100)
    private String pacienteNombre;
    @Column(nullable = false, length = 100)
    private String pacienteEmail;

    // Datos del médico (se copian del servicio de catálogo al agendar)
    @Column(nullable = false)
    private Long medicoId;
    @Column(nullable = false, length = 100)
    private String medicoNombre;
    @Column(nullable = false, length = 80)
    private String especialidad;
    @Column(nullable = false)
    private Integer valorConsulta;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(length = 500)
    private String observaciones;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCita estado = EstadoCita.SOLICITADA;

    @Column(nullable = false)
    private LocalDateTime creadaEn = LocalDateTime.now();
}