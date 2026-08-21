package py.com.sipap.route;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;
import py.com.sipap.dto.TransferenciaRequest;

/**
 * REST API de entrada para transferencias SIPAP (Message Channel REST).
 *
 * <p>Expone un endpoint POST que recibe transferencias en formato JSON.
 * La respuesta inmediata indica si la transferencia fue ACEPTADA_PARA_PROCESAMIENTO
 * o RECHAZADA antes de llegar al broker.</p>
 */
@Component
public class RestApiRoute extends RouteBuilder {

    @Override
    public void configure() {
        rest("/api/v1/transferencias")
                .post()
                .consumes("application/json")
                .produces("application/json")
                .to("direct:procesar-transferencia");

        from("direct:procesar-transferencia")
                .routeId("rest-api-entrada")
                .unmarshal().json(JsonLibrary.Jackson, TransferenciaRequest.class)
                .process("validarRequestProcessor")
                .to("direct:pipeline-principal")
                .marshal().json(JsonLibrary.Jackson);
    }
}
