package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Genera y propaga el identificador de transacción (Correlation Identifier).
 *
 * <p>El identificador se guarda como propiedad del exchange y como header para
 * conservarse a lo largo de todo el flujo (recepción, parseo, validación,
 * enrutamiento y resultado).</p>
 */
public class GeneradorIdTransaccionProcessor implements Processor {

    private static final AtomicLong CONTADOR = new AtomicLong(1);

    @Override
    public void process(Exchange exchange) {
        String id = String.format("TX%06d", CONTADOR.getAndIncrement());
        exchange.setProperty("idTransaccion", id);
        exchange.getMessage().setHeader("idTransaccion", id);
    }
}
