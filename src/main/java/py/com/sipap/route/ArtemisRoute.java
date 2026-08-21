package py.com.sipap.route;

import org.apache.camel.ExchangePattern;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import py.com.sipap.domain.Transferencia;

/**
 * Publica transferencias aceptadas en las colas de Artemis (Message Channel: JMS).
 *
 * <p>Serializa el modelo canónico a JSON y lo envía a la cola de entrada de Artemis.
 * También envía una copia a la cola de auditoría (Wire Tap).</p>
 */
@Component
@ConditionalOnProperty(name = "sipap.broker.habilitado", havingValue = "true", matchIfMissing = true)
public class ArtemisRoute extends RouteBuilder {

    @Value("${sipap.broker.cola-entrada:sipap.entrada}")
    private String colaEntrada;

    @Value("${sipap.broker.cola-auditoria:sipap.auditoria}")
    private String colaAuditoria;

    @Override
    public void configure() {
        from("direct:publicar-artemis")
                .routeId("publicar-artemis")
                .marshal().json(JsonLibrary.Jackson, Transferencia.class)
                .log(LoggingLevel.INFO,
                        "ARTEMIS PUBLICANDO | ${exchangeProperty[idTransaccion]} | cola: " + colaEntrada)
                .setExchangePattern(ExchangePattern.InOnly)
                .to("jms:queue:" + colaEntrada)
                .wireTap("jms:queue:" + colaAuditoria)
                .log(LoggingLevel.INFO,
                        "ARTEMIS PUBLICADO OK | ${exchangeProperty[idTransaccion]}");
    }
}
