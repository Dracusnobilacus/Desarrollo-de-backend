package com.fube.pedidos.clientes;

import com.fube.pedidos.excepciones.RecursoNoEncontradoException;
import com.fube.pedidos.excepciones.ServicioExternoException;
import com.fube.pedidos.excepciones.StockInsuficienteException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Slf4j
@Component
public class InventarioClient {

    private final RestClient restClient;

    public InventarioClient(RestClient.Builder builder,
            @Value("${inventario.url:http://localhost:8081}") String baseUrl) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .requestInterceptor((req, body, execution) -> {
                    String traceId = MDC.get("traceId");
                    if (traceId != null && !traceId.isBlank()) {
                        req.getHeaders().add("X-Trace-Id", traceId);
                    }
                    return execution.execute(req, body);
                })
                .build();
    }

    /**
     * Reserva stock para un ítem específico de un pedido en servicio-inventario.
     */
    public void reservarItem(Long pedidoId, Long productoId, Integer cantidad) {
        if (pedidoId == null || productoId == null || cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("Datos inválidos para reservar stock");
        }
        try {
            Map<String, Object> request = Map.of(
                    "pedidoId", pedidoId,
                    "productoId", productoId,
                    "cantidad", cantidad);
            restClient.post()
                    .uri("/api/inventario/reservas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 409) {
                throw new StockInsuficienteException("Stock insuficiente para el producto ID " + productoId);
            }
            if (status == 404) {
                throw new RecursoNoEncontradoException("Producto no encontrado en inventario ID " + productoId);
            }
            log.error("Error HTTP {} de servicio-inventario al reservar productoId={}: {}",
                    status, productoId, e.getResponseBodyAsString(), e);
            throw new ServicioExternoException(
                    "Error en servicio-inventario al reservar stock (HTTP " + status + ")",
                    HttpStatus.BAD_GATEWAY,
                    e);
        } catch (ResourceAccessException e) {
            log.error("No se pudo conectar con servicio-inventario al reservar productoId={}", productoId, e);
            throw new ServicioExternoException(
                    "servicio-inventario no disponible",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    e);
        }
    }

    /**
     * Libera todas las reservas de stock asociadas a un pedido en servicio-inventario.
     */
    public void liberarReservasPorPedido(Long pedidoId) {
        if (pedidoId == null) {
            throw new IllegalArgumentException("El ID del pedido es obligatorio para liberar stock");
        }
        try {
            restClient.delete()
                    .uri("/api/inventario/pedidos/{pedidoId}/reservas", pedidoId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 404) {
                throw new RecursoNoEncontradoException("Reservas no encontradas en inventario para pedido ID " + pedidoId);
            }
            log.error("Error HTTP {} de servicio-inventario al liberar reservas del pedidoId={}: {}",
                    status, pedidoId, e.getResponseBodyAsString(), e);
            throw new ServicioExternoException(
                    "Error en servicio-inventario al liberar stock (HTTP " + status + ")",
                    HttpStatus.BAD_GATEWAY,
                    e);
        } catch (ResourceAccessException e) {
            log.error("No se pudo conectar con servicio-inventario al liberar reservas del pedidoId={}", pedidoId, e);
            throw new ServicioExternoException(
                    "servicio-inventario no disponible al liberar stock",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    e);
        }
    }
}
