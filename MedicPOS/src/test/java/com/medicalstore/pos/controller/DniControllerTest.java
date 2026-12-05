package com.medicalstore.pos.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medicalstore.pos.client.FactilizaClient;
import com.medicalstore.pos.service.DniService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DniControllerTest {

    @Test
    void mapsFactilizaClientErrorsToBadGateway() {
        DniService dniService = mock(DniService.class);
        when(dniService.consultarDni("72953440"))
                .thenThrow(new FactilizaClient.FactilizaException("Factiliza respondió con HTTP 400", 400));
        DniController controller = new DniController(dniService);

        assertEquals(HttpStatus.BAD_GATEWAY, controller.consultarDni("72953440").getStatusCode());
    }

    @Test
    void mapsFactilizaNotFoundToNotFound() {
        DniService dniService = mock(DniService.class);
        when(dniService.consultarDni("72953440"))
                .thenThrow(new FactilizaClient.FactilizaException("DNI no encontrado", 404));
        DniController controller = new DniController(dniService);

        assertEquals(HttpStatus.NOT_FOUND, controller.consultarDni("72953440").getStatusCode());
    }
}
