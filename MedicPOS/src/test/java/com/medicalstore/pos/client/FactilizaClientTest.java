package com.medicalstore.pos.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

class FactilizaClientTest {

    @Test
    void shouldReportClientStatusWhenErrorBodyIsEmpty() {
        FactilizaClient client = client(HttpStatus.BAD_REQUEST, "");

        FactilizaClient.FactilizaException exception = assertThrows(
                FactilizaClient.FactilizaException.class,
                () -> client.consultarDni("72953440").block());

        assertEquals(400, exception.getStatusCode());
        assertTrue(exception.getMessage().contains("HTTP 400"));
        assertTrue(exception.getMessage().contains("sin cuerpo"));
    }

    @Test
    void shouldPreserveProviderMessageForClientErrors() {
        FactilizaClient client = client(HttpStatus.BAD_REQUEST, "{\"message\":\"DNI inválido\"}");

        FactilizaClient.FactilizaException exception = assertThrows(
                FactilizaClient.FactilizaException.class,
                () -> client.consultarDni("72953440").block());

        assertEquals(400, exception.getStatusCode());
        assertTrue(exception.getMessage().contains("HTTP 400"));
        assertTrue(exception.getMessage().contains("DNI inválido"));
    }

    @Test
    void shouldReportStatusWhenSuccessfulResponseHasNoBody() {
        FactilizaClient client = client(HttpStatus.NO_CONTENT, "");

        FactilizaClient.FactilizaException exception = assertThrows(
                FactilizaClient.FactilizaException.class,
                () -> client.consultarDni("72953440").block());

        assertEquals(204, exception.getStatusCode());
        assertTrue(exception.getMessage().contains("HTTP 204"));
        assertTrue(exception.getMessage().contains("sin cuerpo"));
    }

    @Test
    void shouldStillParseSuccessfulResponse() {
        String body = """
                {
                  "success": true,
                  "status": 200,
                  "message": "Consulta exitosa",
                  "data": {
                    "numero": "72953440",
                    "nombres": "ANA",
                    "apellido_paterno": "PRUEBA",
                    "apellido_materno": "DEMO",
                    "nombre_completo": "ANA PRUEBA DEMO"
                  }
                }
                """;
        FactilizaClient client = client(HttpStatus.OK, body);

        var response = client.consultarDni("72953440").block();

        assertEquals("ANA", response.getNombres());
        assertEquals("PRUEBA DEMO", response.getApellidos());
    }

    private FactilizaClient client(HttpStatus status, String body) {
        WebClient.Builder builder = WebClient.builder()
                .exchangeFunction(request -> Mono.just(
                        ClientResponse.create(status)
                                .header("Content-Type", "application/json")
                                .body(body)
                                .build()));
        return new FactilizaClient(builder, "https://factiliza.test", "test-token", 5000, 3000);
    }
}
