package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import py.com.sipap.domain.ResultadoTransferencia;

/**
 * Construye el resultado de una transferencia rechazada (Dead Letter Channel).
 *
 * <p>El motivo del rechazo se obtiene de la propiedad {@code motivoRechazo}
 * (establecida por la validación o el enrutamiento) o, en su defecto, de la
 * excepción capturada por el {@code onException}.</p>
 */
public class RechazoProcessor implements Processor {

    public static final String ESTADO_RECHAZADA = "RECHAZADA";

    @Override
    public void process(Exchange exchange) {
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        String motivo = exchange.getProperty("motivoRechazo", String.class);

        if (motivo == null) {
            Exception causa = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
            motivo = causa != null ? causa.getMessage() : "Motivo de rechazo desconocido";
        }

        ResultadoTransferencia resultado = new ResultadoTransferencia(
                idTransaccion != null ? idTransaccion : "DESCONOCIDO",
                ESTADO_RECHAZADA, motivo);
        exchange.getMessage().setBody(resultado);
    }
}
