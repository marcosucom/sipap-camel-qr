package py.com.sipap.route;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import py.com.sipap.processor.AuditoriaProcessor;

/**
 * Canal de auditoría (Wire Tap).
 *
 * <p>Recibe una copia de cada mensaje entrante sin interferir con el flujo
 * principal; permite registrar la cadena QR original para trazabilidad.</p>
 */
@Component
public class AuditoriaRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:auditoria")
                .routeId("auditoria-wiretap")
                .process(new AuditoriaProcessor());
    }
}
