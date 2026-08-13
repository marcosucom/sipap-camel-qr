package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Audita el mensaje recibido sin alterar el flujo principal (Wire Tap).
 *
 * <p>Registra el identificador de transacción y la cadena QR original para
 * efectos de trazabilidad; nunca modifica el body ni las propiedades.</p>
 */
public class AuditoriaProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaProcessor.class);

    @Override
    public void process(Exchange exchange) {
        String qr = exchange.getMessage().getBody(String.class);
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        LOG.info("AUDITORÍA [Wire Tap] | idTransaccion={} | QR recibido: {}",
                idTransaccion == null ? "-" : idTransaccion, qr);
    }
}
