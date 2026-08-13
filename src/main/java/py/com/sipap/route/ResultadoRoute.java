package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;
import py.com.sipap.domain.ResultadoTransferencia;

/**
 * Formateador común del resultado (Message Translator hacia JSON).
 *
 * <p>Tanto los consumidores como el canal de rechazados envían aquí su
 * {@link ResultadoTransferencia}, que se serializa a JSON y se imprime para
 * evidenciar el resultado de cada transacción.</p>
 */
@Component
public class ResultadoRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:resultado")
                .routeId("formateador-resultado")
                .marshal().json(JsonLibrary.Jackson, ResultadoTransferencia.class)
                .log(LoggingLevel.INFO, "RESULTADO | ${body}");
    }
}
