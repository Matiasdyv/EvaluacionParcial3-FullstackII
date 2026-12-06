package cl.duoc.saludtotal.client;

import cl.duoc.saludtotal.dto.MedicoCatalogo;
import cl.duoc.saludtotal.exception.RecursoNoEncontradoException;
import cl.duoc.saludtotal.exception.ServicioNoDisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Llama al microservicio de catálogo para consultar los datos de un médico. */
@Component
public class CatalogoClient {

    private final RestClient http;

    public CatalogoClient(@Value("${catalogo.url}") String url) {
        this.http = RestClient.create(url);
    }

    public MedicoCatalogo obtenerMedico(Long id) {
        try {
            return http.get().uri("/api/v1/medicos/{id}", id).retrieve().body(MedicoCatalogo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RecursoNoEncontradoException("Médico no encontrado: " + id);
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("El servicio de catálogo no está disponible.");
        }
    }
}