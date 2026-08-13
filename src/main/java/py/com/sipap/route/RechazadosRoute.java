package py.com.sipap.route;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import py.com.sipap.processor.RechazoProcessor;

/**
 * Canal de mensajes rechazados (Dead Letter Channel).
 *
 * <p>Recibe todo mensaje inválido (error de parsing, validación o destino no
 * disponible) y produce el resultado de rechazo en el mismo formato común que
 * los resultados procesados, conservando el identificador de transacción.</p>
 */
@Component
public class RechazadosRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:rechazados")
                .routeId("rechazados-dead-letter")
                .process(new RechazoProcessor())
                .to("direct:resultado");
    }
}
