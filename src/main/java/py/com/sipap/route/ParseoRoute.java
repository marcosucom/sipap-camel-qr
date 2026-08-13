package py.com.sipap.route;

import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import py.com.sipap.parser.QrTlvException;
import py.com.sipap.processor.ParseoProcessor;

/**
 * Filtro de interpretación (Pipes and Filters) y manejo de errores (Dead Letter Channel).
 *
 * <p>Transforma la cadena TLV en el modelo canónico (Message Translator). Si la
 * estructura TLV es inválida, la excepción {@link QrTlvException} es capturada
 * por el {@code onException}, se registra el motivo y el mensaje se deriva al
 * canal de rechazados sin llegar a ningún consumidor bancario.</p>
 */
@Component
public class ParseoRoute extends RouteBuilder {

    @Override
    public void configure() {
        onException(QrTlvException.class)
                .handled(true)
                .log(LoggingLevel.ERROR,
                        "MENSAJE DESCARTADO [Dead Letter Channel] | ${exchangeProperty[idTransaccion]} | "
                                + "causa: ${exception.message}")
                .process(exchange -> {
                    Exception causa = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
                    exchange.setProperty("motivoRechazo",
                            causa != null ? causa.getMessage() : "QR inválido");
                })
                .to("direct:rechazados");

        from("direct:parseo")
                .routeId("parseo-tlv")
                .process(new ParseoProcessor())
                .to("direct:validacion");
    }
}
