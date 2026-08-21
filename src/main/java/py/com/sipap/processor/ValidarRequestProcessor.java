package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import py.com.sipap.domain.ResultadoTransferencia;
import py.com.sipap.dto.TransferenciaRequest;

/**
 * Valida que el request REST contenga los campos mínimos obligatorios.
 */
public class ValidarRequestProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(ValidarRequestProcessor.class);

    @Override
    public void process(Exchange exchange) {
        TransferenciaRequest request = exchange.getMessage().getBody(TransferenciaRequest.class);

        if (request == null) {
            exchange.getMessage().setHeader("CamelHttpResponseCode", 400);
            exchange.getMessage().setBody(new ResultadoTransferencia(null, "RECHAZADA",
                    "Request body vacío o inválido"));
            exchange.setProperty("requestValido", false);
            return;
        }

        StringBuilder errores = new StringBuilder();

        if (request.getIdTransaccion() == null || request.getIdTransaccion().isBlank()) {
            errores.append("id_transaccion requerido; ");
        }
        if (request.getFechaTransaccion() == null || request.getFechaTransaccion().isBlank()) {
            errores.append("fecha_transaccion requerido; ");
        }
        if (request.getQr() == null || request.getQr().isBlank()) {
            errores.append("qr requerido; ");
        }

        if (errores.length() > 0) {
            String msg = errores.toString().trim();
            LOG.warn("REQUEST INVALIDO | {}", msg);
            exchange.getMessage().setHeader("CamelHttpResponseCode", 400);
            exchange.getMessage().setBody(new ResultadoTransferencia(
                    request.getIdTransaccion(), "RECHAZADA", msg));
            exchange.setProperty("requestValido", false);
        } else {
            exchange.setProperty("requestValido", true);
            exchange.setProperty("idTransaccion", request.getIdTransaccion());
            exchange.getMessage().setHeader("idTransaccion", request.getIdTransaccion());
            exchange.getMessage().setHeader("fecha_transaccion", request.getFechaTransaccion());
            exchange.getMessage().setHeader("qr_original", request.getQr());
            exchange.getMessage().setBody(request.getQr());
        }
    }
}
