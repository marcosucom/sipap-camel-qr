package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import py.com.sipap.processor.ValidacionProcessor;

/**
 * Validación del modelo canónico (Message Filter).
 *
 * <p>Después de validar las reglas de negocio, solo los mensajes válidos
 * continúan hacia el enrutamiento; los inválidos se filtran y se derivan al
 * canal de rechazados con el motivo registrado.</p>
 */
@Component
public class ValidacionRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:validacion")
                .routeId("validacion-filtro")
                .process(new ValidacionProcessor())
                .choice()
                    .when(exchangeProperty("transferenciaValida").isEqualTo(true))
                        .to("direct:enrutamiento")
                    .otherwise()
                        .log(LoggingLevel.WARN,
                                "MENSAJE INVÁLIDO FILTRADO [Message Filter] | "
                                        + "${exchangeProperty[idTransaccion]} | "
                                        + "motivo: ${exchangeProperty[motivoRechazo]}")
                        .to("direct:rechazados");
    }
}
