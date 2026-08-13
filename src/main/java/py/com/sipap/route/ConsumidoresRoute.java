package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.processor.ResultadoProcesadaProcessor;

/**
 * Consumidores simulados de los bancos (Message Channel: direct:itau, direct:atlas,
 * direct:familiar).
 *
 * <p>Cada consumidor trabaja exclusivamente con el modelo canónico JSON
 * (nunca con la cadena TLV original): imprime el modelo recibido y produce el
 * resultado de la transferencia en el formato común.</p>
 */
@Component
public class ConsumidoresRoute extends RouteBuilder {

    @Override
    public void configure() {
        consumidor("direct:itau", "consumidor-itau", "ITAU (0015)");
        consumidor("direct:atlas", "consumidor-atlas", "ATLAS (0007)");
        consumidor("direct:familiar", "consumidor-familiar", "FAMILIAR (0020)");
    }

    private void consumidor(String canal, String routeId, String nombre) {
        from(canal)
                .routeId(routeId)
                .log(LoggingLevel.INFO,
                        "CONSUMIDOR [" + nombre + "] | ${exchangeProperty[idTransaccion]} | "
                                + "modelo canónico recibido: ${body}")
                .marshal().json(JsonLibrary.Jackson, Transferencia.class)
                .log(LoggingLevel.INFO,
                        "CONSUMIDOR [" + nombre + "] | ${exchangeProperty[idTransaccion]} | "
                                + "JSON del modelo: ${body}")
                .process(new ResultadoProcesadaProcessor())
                .to("direct:resultado");
    }
}
