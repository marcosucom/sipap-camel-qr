package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import py.com.sipap.validation.CatalogoBancos;

/**
 * Enrutamiento por contenido (Content-Based Router).
 *
 * <p>Selecciona el consumidor del banco destino según el {@code codigo_entidad}
 * presente en el modelo canónico. Los códigos reconocidos por el BCP pero sin
 * consumidor simulado (o cualquier destino no contemplado) se derivan al canal
 * de rechazados como fallback.</p>
 */
@Component
public class EnrutamientoRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:enrutamiento")
                .routeId("enrutamiento-content-based-router")
                .choice()
                    .when(header("codigo_entidad").isEqualTo(CatalogoBancos.ITAU))
                        .log(LoggingLevel.INFO,
                                "ROUTER [Content-Based Router] | ${exchangeProperty[idTransaccion]} | "
                                        + "destino: " + CatalogoBancos.nombreDe(CatalogoBancos.ITAU))
                        .to("direct:itau")
                    .when(header("codigo_entidad").isEqualTo(CatalogoBancos.ATLAS))
                        .log(LoggingLevel.INFO,
                                "ROUTER [Content-Based Router] | ${exchangeProperty[idTransaccion]} | "
                                        + "destino: " + CatalogoBancos.nombreDe(CatalogoBancos.ATLAS))
                        .to("direct:atlas")
                    .when(header("codigo_entidad").isEqualTo(CatalogoBancos.FAMILIAR))
                        .log(LoggingLevel.INFO,
                                "ROUTER [Content-Based Router] | ${exchangeProperty[idTransaccion]} | "
                                        + "destino: " + CatalogoBancos.nombreDe(CatalogoBancos.FAMILIAR))
                        .to("direct:familiar")
                    .otherwise()
                        .log(LoggingLevel.WARN,
                                "ROUTER [Content-Based Router] | ${exchangeProperty[idTransaccion]} | "
                                        + "destino sin consumidor simulado")
                        .process(exchange -> {
                            String codigo = exchange.getMessage().getHeader("codigo_entidad", String.class);
                            exchange.setProperty("motivoRechazo",
                                    "Banco destino no disponible en la simulación: "
                                            + (codigo != null ? codigo : "DESCONOCIDO"));
                        })
                        .to("direct:rechazados");
    }
}
