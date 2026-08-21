package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.processor.*;

/**
 * Consumidores bancarios que leen desde colas de Artemis (Message Channel: JMS).
 *
 * <p>Cada consumidor:
 * 1. Lee el mensaje de su cola (sipap.banco.X)
 * 2. Valida la fecha_transaccion
 * 3. Invoca al banco mock via REST (Request-Reply)
 * 4. Genera el resultado asociado con id_transaccion (Correlation Identifier)</p>
 *
 * <p>Además incluye un consumidor de rechazados y un consumidor de auditoría.</p>
 */
@Component
@ConditionalOnProperty(name = "sipap.broker.habilitado", havingValue = "true", matchIfMissing = true)
public class ConsumidoresArtemisRoute extends RouteBuilder {

    @Value("${sipap.mock.banco-url:http://localhost:9999}")
    private String bancoMockUrl;

    private final ValidacionFechaProcessor validacionFechaProcessor = new ValidacionFechaProcessor();
    private final AuditoriaStoreProcessor auditoriaStoreProcessor = new AuditoriaStoreProcessor();

    @Override
    public void configure() {
        consumidorBanco("jms:queue:sipap.banco.itau", "consumidor-artemis-itau", "ITAU", "0015");
        consumidorBanco("jms:queue:sipap.banco.atlas", "consumidor-artemis-atlas", "ATLAS", "0007");
        consumidorBanco("jms:queue:sipap.banco.familiar", "consumidor-artemis-familiar", "FAMILIAR", "0020");

        from("jms:queue:sipap.auditoria")
                .routeId("consumidor-auditoria-jms")
                .unmarshal().json(com.fasterxml.jackson.databind.ObjectMapper.class, Transferencia.class)
                .process(auditoriaStoreProcessor)
                .log(LoggingLevel.INFO,
                        "AUDITORIA JMS | ${body.idTransaccion} | transferencia registrada en store");
    }

    private void consumidorBanco(String cola, String routeId, String nombre, String codigoBanco) {
        from(cola)
                .routeId(routeId)
                .unmarshal().json(com.fasterxml.jackson.databind.ObjectMapper.class, Transferencia.class)
                .log(LoggingLevel.INFO,
                        "CONSUMIDOR [" + nombre + "] | ${body.idTransaccion} | mensaje recibido de Artemis")
                .process(exchange -> {
                    Transferencia t = exchange.getMessage().getBody(Transferencia.class);
                    exchange.setProperty("idTransaccion", t.getIdTransaccion());
                    exchange.getMessage().setHeader("idTransaccion", t.getIdTransaccion());
                    exchange.getMessage().setHeader("fecha_transaccion",
                            exchange.getMessage().getHeader("fecha_transaccion", String.class));
                })
                .process(validacionFechaProcessor)
                .choice()
                    .when(exchangeProperty("fechaValida").isEqualTo(true))
                        .log(LoggingLevel.INFO,
                                "CONSUMIDOR [" + nombre + "] | ${exchangeProperty[idTransaccion]} | "
                                        + "fecha validada OK, invocando banco mock")
                        .marshal().json(JsonLibrary.Jackson, Transferencia.class)
                        .setHeader("CamelHttpMethod", constant("POST"))
                        .setHeader("Content-Type", constant("application/json"))
                        .setHeader("id_transaccion_correlation", exchangeProperty("idTransaccion"))
                        .toD(bancoMockUrl + "/api/v1/pago?bridgeEndpoint=true&throwExceptionOnFailure=false")
                        .process("bancoMockResponseProcessor")
                    .otherwise()
                        .log(LoggingLevel.WARN,
                                "CONSUMIDOR [" + nombre + "] | ${exchangeProperty[idTransaccion]} | "
                                        + "RECHAZADA_FECHA: ${exchangeProperty[motivoRechazo]}")
                        .process(exchange -> {
                            String id = exchange.getProperty("idTransaccion", String.class);
                            String motivo = exchange.getProperty("motivoRechazo", String.class);
                            exchange.getMessage().setBody(
                                    new py.com.sipap.domain.ResultadoTransferencia(
                                            id, "RECHAZADA_FECHA", motivo));
                        })
                .end()
                .marshal().json(JsonLibrary.Jackson)
                .log(LoggingLevel.INFO,
                        "CONSUMIDOR [" + nombre + "] | RESULTADO | ${body}");
    }
}
