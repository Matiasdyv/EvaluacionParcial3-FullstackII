package cl.duoc.saludtotal.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Levanta el gateway real y un servidor HTTP falso por cada microservicio (auth, catalogo, citas, contacto).
 * Cada servidor falso responde con su nombre y la ruta que recibió, así se comprueba que cada alias
 * llega al servicio correcto con el nombre real, sin necesitar MySQL ni los servicios verdaderos.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {"server.port=18080", "CORS_ALLOWED_ORIGINS=http://front.test"})
class GatewayRoutingTest {

    private static final Map<String, HttpServer> servicios = new ConcurrentHashMap<>();
    private static final HttpClient http = HttpClient.newHttpClient();

    private static HttpServer levantar(String nombre) {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/", ex -> {
                String auth = ex.getRequestHeaders().getFirst("Authorization");
                String rid = ex.getRequestHeaders().getFirst("X-Request-Id");
                responder(ex, 200, "{\"servicio\":\"" + nombre + "\",\"uri\":\"" + ex.getRequestURI()
                        + "\",\"auth\":\"" + auth + "\",\"rid\":" + (rid != null) + "}");
            });
            s.start();
            return s;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String urlDe(String nombre) {
        return "http://127.0.0.1:" + servicios.computeIfAbsent(nombre, GatewayRoutingTest::levantar)
                .getAddress().getPort();
    }

    @DynamicPropertySource
    static void rutas(DynamicPropertyRegistry registry) {
        // Se evalúa al crear el contexto: los servicios falsos deben existir antes para conocer su puerto.
        registry.add("AUTH_URL", () -> urlDe("auth"));
        registry.add("CATALOGO_URL", () -> urlDe("catalogo"));
        registry.add("CITAS_URL", () -> urlDe("citas"));
        registry.add("CONTACTO_URL", () -> urlDe("contacto"));
    }

    @AfterAll
    static void detenerServiciosFalsos() {
        servicios.values().forEach(s -> s.stop(0));
    }

    private static void responder(HttpExchange ex, int estado, String cuerpo) throws IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(estado, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private HttpResponse<String> get(String ruta, String... cabeceras) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:18080" + ruta)).GET();
        if (cabeceras.length > 0) {
            b.headers(cabeceras);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @ParameterizedTest(name = "{0} -> servicio {1} -> {2}")
    @CsvSource({
            "/api/v1/acceso/login,                auth,     /api/v1/auth/login",
            "/api/v1/pacientes/3,                 auth,     /api/v1/usuarios/3",
            "/api/v1/profesionales/2,             catalogo, /api/v1/medicos/2",
            "/api/v1/areas,                       catalogo, /api/v1/especialidades",
            "/api/v1/reservas/mias,               citas,    /api/v1/citas/mias",
            "/api/v1/reservas/7/pago,             citas,    /api/v1/citas/7/pago",
            "/api/v1/reservas?estado=SOLICITADA,  citas,    /api/v1/citas?estado=SOLICITADA",
            "/api/v1/cobros,                      citas,    /api/v1/pagos",
            "/api/v1/estadisticas/resumen,        citas,    /api/v1/reportes/resumen",
            "/api/v1/consultas,                   contacto, /api/v1/mensajes-contacto"
    })
    void cadaAliasLlegaAlServicioCorrectoConElNombreReal(String alias, String servicio, String rutaReal) throws Exception {
        HttpResponse<String> r = get(alias);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"servicio\":\"" + servicio + "\""), r.body());
        assertTrue(r.body().contains("\"uri\":\"" + rutaReal + "\""), r.body());
    }

    @ParameterizedTest
    @CsvSource({
            "/api/v1/medicos",
            "/api/v1/especialidades",
            "/api/v1/citas/mias",
            "/api/v1/auth/login",
            "/api/v1/usuarios",
            "/api/v1/mensajes-contacto"
    })
    void losNombresRealesDeLosServiciosNoSeExponen(String rutaReal) throws Exception {
        assertEquals(404, get(rutaReal).statusCode());
    }

    @Test
    void reenviaAuthorizationYAgregaRequestId() throws Exception {
        HttpResponse<String> r = get("/api/v1/reservas/mias", "Authorization", "Bearer abc.def.ghi");
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"auth\":\"Bearer abc.def.ghi\""), r.body());
        assertTrue(r.body().contains("\"rid\":true"), r.body());
        assertNotNull(r.headers().firstValue("X-Request-Id").orElse(null));
    }

    @Test
    void rutaDesconocidaDa404() throws Exception {
        assertEquals(404, get("/otra-cosa").statusCode());
    }

    @Test
    void corsSoloPermiteElOrigenConfigurado() throws Exception {
        HttpResponse<String> ok = get("/api/v1/areas", "Origin", "http://front.test");
        assertEquals("http://front.test", ok.headers().firstValue("Access-Control-Allow-Origin").orElse(null));

        HttpResponse<String> ajeno = get("/api/v1/areas", "Origin", "http://malo.test");
        assertNull(ajeno.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
    }
}