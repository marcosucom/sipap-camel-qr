package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Fallback cuando el broker Artemis está deshabilitado (tests).
 * Simula la publicación sin enviar a JMS.
 */
@Component
@ConditionalOnProperty(name = "sipap.broker.habilitado", havingValue = "false")
public class NoOpArtemisRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:publicar-artemis")
                .routeId("publicar-artemis-noop")
                .log(LoggingLevel.INFO,
                        "ARTEMIS NOOP (broker deshabilitado) | ${exchangeProperty[idTransaccion]}");
    }
}
