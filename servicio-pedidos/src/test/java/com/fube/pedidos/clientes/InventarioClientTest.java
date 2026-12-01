package com.fube.pedidos.clientes;

import com.fube.pedidos.excepciones.RecursoNoEncontradoException;
import com.fube.pedidos.excepciones.ServicioExternoException;
import com.fube.pedidos.excepciones.StockInsuficienteException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class InventarioClientTest {

    private InventarioClient inventarioClient;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        inventarioClient = new InventarioClient(builder, "http://localhost:8081");
    }

    @Test
    void testReservarItem_Exitoso() {
        mockServer.expect(requestTo("http://localhost:8081/api/inventario/reservas"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":1,\"productoId\":10,\"pedidoId\":1,\"cantidad\":2,\"estado\":\"ACTIVA\"}"));

        assertDoesNotThrow(() -> inventarioClient.reservarItem(1L, 10L, 2));
        mockServer.verify();
    }

    @Test
    void testReservarItem_SinStock_LanzaStockInsuficienteException() {
        mockServer.expect(requestTo("http://localhost:8081/api/inventario/reservas"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertThrows(StockInsuficienteException.class, () -> inventarioClient.reservarItem(1L, 10L, 500));
        mockServer.verify();
    }

    @Test
    void testReservarItem_ProductoNoEncontrado_LanzaRecursoNoEncontradoException() {
        mockServer.expect(requestTo("http://localhost:8081/api/inventario/reservas"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(RecursoNoEncontradoException.class, () -> inventarioClient.reservarItem(1L, 999L, 2));
        mockServer.verify();
    }

    @Test
    void testReservarItem_ErrorServidor_LanzaServicioExternoException() {
        mockServer.expect(requestTo("http://localhost:8081/api/inventario/reservas"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        ServicioExternoException ex = assertThrows(ServicioExternoException.class,
                () -> inventarioClient.reservarItem(1L, 10L, 2));
        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatus());
        mockServer.verify();
    }

    @Test
    void testLiberarReservasPorPedido_Exitoso() {
        mockServer.expect(requestTo("http://localhost:8081/api/inventario/pedidos/1/reservas"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertDoesNotThrow(() -> inventarioClient.liberarReservasPorPedido(1L));
        mockServer.verify();
    }

    @Test
    void testLiberarReservasPorPedido_CuandoNoExiste_LanzaRecursoNoEncontradoException() {
        mockServer.expect(requestTo("http://localhost:8081/api/inventario/pedidos/99/reservas"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(RecursoNoEncontradoException.class, () -> inventarioClient.liberarReservasPorPedido(99L));
        mockServer.verify();
    }
}
