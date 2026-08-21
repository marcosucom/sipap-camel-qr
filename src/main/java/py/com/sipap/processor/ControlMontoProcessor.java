package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import py.com.sipap.domain.Transferencia;

/**
 * Control de monto antes de publicar en Artemis (Message Filter).
 *
 * <p>Si el monto es mayor a 10.000.000, la transferencia se rechaza
 * sin llegar al broker. El monto se obtiene del modelo canónico ya parseado.</p>
 */
public class ControlMontoProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(ControlMontoProcessor.class);
    public static final long LIMITE_MONTO = 10_000_000L;
    public static final String MENSAJE_RECHAZO = "El monto supera máximo permitido";

    @Override
    public void process(Exchange exchange) {
        Transferencia transferencia = exchange.getMessage().getBody(Transferencia.class);
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);

        Long monto = transferencia.getTransactionAmount();

        if (monto != null && monto > LIMITE_MONTO) {
            LOG.warn("CONTROL MONTO [Message Filter] | {} | monto {} supera limite {}",
                    idTransaccion, monto, LIMITE_MONTO);
            exchange.setProperty("controlMontoValido", false);
            exchange.setProperty("motivoRechazo", MENSAJE_RECHAZO);
        } else {
            exchange.setProperty("controlMontoValido", true);
        }
    }
}
