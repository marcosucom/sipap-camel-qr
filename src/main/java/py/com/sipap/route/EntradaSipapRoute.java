package py.com.sipap.route;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

/**
 * Canal de entrada (Message Channel).
 *
 * <p>Recibe las cadenas QR de los productores. Antes de continuar con el
 * procesamiento realiza una auditoría de los mensajes sin alterar el flujo
 * principal (Wire Tap) y luego encadena el primer filtro del patrón
 * Pipes and Filters: la recepción.</p>
 */
@Component
public class EntradaSipapRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:sipap-in")
                .routeId("receptor-sipap")
                .wireTap("direct:auditoria")
                .to("direct:parseo");
    }
}
