package py.com.sipap.route;

import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import py.com.sipap.domain.ResultadoTransferencia;
import py.com.sipap.processor.*;

/**
 * Pipeline principal de procesamiento para transferencias recibidas vía REST.
 *
 * <p>Secuencia: validación request → parseo TLV → validación reglas negocio →
 * control monto → idempotencia → publicación en Artemis + auditoría.</p>
 */
@Component
public class EntradaRestRoute extends RouteBuilder {

    private final IdempotenciaProcessor idempotenciaProcessor;

    public EntradaRestRoute() {
        this.idempotenciaProcessor = new IdempotenciaProcessor(60);
    }

    @Override
    public void configure() {
        onException(Exception.class)
                .handled(true)
                .log(LoggingLevel.ERROR, "ERROR INESPERADO | ${exchangeProperty[idTransaccion]} | ${exception.message}")
                .process(exchange -> {
                    String id = exchange.getProperty("idTransaccion", String.class);
                    Exception ex = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
                    exchange.getMessage().setBody(new ResultadoTransferencia(
                            id, "ERROR", "Error interno del servidor: " + (ex != null ? ex.getMessage() : "desconocido")));
                    exchange.getMessage().setHeader("CamelHttpResponseCode", 500);
                });

        from("direct:pipeline-principal")
                .routeId("pipeline-principal")
                .choice()
                    .when(exchangeProperty("requestValido").isEqualTo(false))
                        .log(LoggingLevel.WARN, "REQUEST INVALIDO | rechazado antes del pipeline")
                    .otherwise()
                        .to("direct:parseo-validar-control")
                .end();

        from("direct:parseo-validar-control")
                .routeId("parseo-validar-control")
                .process(new ParseoProcessor())
                .process(new ValidacionProcessor())
                .choice()
                    .when(exchangeProperty("transferenciaValida").isEqualTo(true))
                        .to("direct:control-monto-idempotencia")
                    .otherwise()
                        .log(LoggingLevel.WARN,
                                "RECHAZADA POR VALIDACION | ${exchangeProperty[idTransaccion]}")
                        .process(new RechazoProcessor())
                        .setHeader("CamelHttpResponseCode", constant(422))
                .end();

        from("direct:control-monto-idempotencia")
                .routeId("control-monto-idempotencia")
                .process(new ControlMontoProcessor())
                .choice()
                    .when(exchangeProperty("controlMontoValido").isEqualTo(false))
                        .log(LoggingLevel.WARN, "RECHAZADA POR MONTO | ${exchangeProperty[idTransaccion]}")
                        .process(new RechazoProcessor())
                        .setHeader("CamelHttpResponseCode", constant(422))
                    .otherwise()
                        .to("direct:verificar-idempotencia")
                .end();

        from("direct:verificar-idempotencia")
                .routeId("verificar-idempotencia")
                .process(idempotenciaProcessor)
                .choice()
                    .when(exchangeProperty("esDuplicada").isEqualTo(true))
                        .log(LoggingLevel.WARN, "DUPLICADA | ${exchangeProperty[idTransaccion]}")
                        .process(exchange -> {
                            String id = exchange.getProperty("idTransaccion", String.class);
                            String motivo = exchange.getProperty("motivoRechazo", String.class);
                            exchange.getMessage().setBody(new ResultadoTransferencia(id, "DUPLICADA", motivo));
                        })
                        .setHeader("CamelHttpResponseCode", constant(409))
                    .otherwise()
                        .process(new AuditoriaStoreProcessor())
                        .log(LoggingLevel.INFO,
                                "ACEPTADA | ${exchangeProperty[idTransaccion]} | enviando a Artemis")
                        .to("direct:publicar-artemis")
                        .process(exchange -> {
                            String id = exchange.getProperty("idTransaccion", String.class);
                            exchange.getMessage().setBody(new ResultadoTransferencia(
                                    id, "ACEPTADA_PARA_PROCESAMIENTO", "Transferencia enviada a la cola"));
                        })
                        .setHeader("CamelHttpResponseCode", constant(202))
                .end();
    }
}
