package py.com.sipap.processor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import py.com.sipap.domain.ResultadoTransferencia;

/**
 * Procesa la respuesta del banco mock (Request-Reply pattern).
 *
 * <p>Interpreta la respuesta HTTP del mock y genera el resultado
 * correspondiente: PROCESADA si el banco aprobó, RECHAZADA_BANCO si
 * rechazó, o ERROR_BANCO si hubo error de conexión.</p>
 */
public class BancoMockResponseProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(BancoMockResponseProcessor.class);
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void process(Exchange exchange) {
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        Integer httpCodeObj = exchange.getMessage().getHeader("CamelHttpResponseCode", Integer.class);
        int httpCode = httpCodeObj != null ? httpCodeObj : 200;
        String body = exchange.getMessage().getBody(String.class);

        if (httpCode >= 400 || body == null) {
            LOG.error("BANCO MOCK [Request-Reply] | {} | error HTTP {}: {}",
                    idTransaccion, httpCode, body);
            exchange.getMessage().setBody(new ResultadoTransferencia(
                    idTransaccion, "ERROR_BANCO",
                    "Error del banco mock: HTTP " + httpCode));
            return;
        }

        try {
            JsonNode json = mapper.readTree(body);
            String estado = json.has("estado") ? json.get("estado").asText() : "";
            String codigo = json.has("codigo_respuesta") ? json.get("codigo_respuesta").asText() : "";

            if ("APROBADO".equals(estado) && "00".equals(codigo)) {
                LOG.info("BANCO MOCK [Request-Reply] | {} | APROBADO por banco mock", idTransaccion);
                exchange.getMessage().setBody(new ResultadoTransferencia(
                        idTransaccion, "PROCESADA",
                        "Transferencia procesada exitosamente por el banco"));
            } else {
                LOG.warn("BANCO MOCK [Request-Reply] | {} | RECHAZADO por banco: {} ({})",
                        idTransaccion, estado, codigo);
                exchange.getMessage().setBody(new ResultadoTransferencia(
                        idTransaccion, "RECHAZADA_BANCO",
                        "Banco rechazó la transferencia: " + estado + " (código " + codigo + ")"));
            }
        } catch (Exception e) {
            LOG.error("BANCO MOCK [Request-Reply] | {} | error parseando respuesta: {}",
                    idTransaccion, e.getMessage());
            exchange.getMessage().setBody(new ResultadoTransferencia(
                    idTransaccion, "ERROR_BANCO",
                    "Error interpretando respuesta del banco: " + e.getMessage()));
        }
    }
}
