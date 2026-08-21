package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Idempotent Receiver: evita que una misma transferencia sea procesada más de una vez.
 *
 * <p>Almacena los id_transaccion procesados en un ConcurrentHashMap con TTL configurable.
 * Si el id ya existe, rechaza el mensaje como DUPLICADA.</p>
 *
 * <p>Limitación: este almacenamiento es local a la instancia de la JVM.
 * En un entorno multi-instancia se requeriría un store distribuido (Redis, DB).</p>
 */
public class IdempotenciaProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(IdempotenciaProcessor.class);

    private final ConcurrentHashMap<String, Instant> procesados = new ConcurrentHashMap<>();
    private final long ttlMillis;

    public IdempotenciaProcessor(long ttlMinutes) {
        this.ttlMillis = ttlMinutes * 60 * 1000;
    }

    @Override
    public void process(Exchange exchange) {
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        if (idTransaccion == null) {
            idTransaccion = exchange.getMessage().getHeader("idTransaccion", String.class);
        }

        limpiarExpirados();

        Instant anterior = procesados.putIfAbsent(idTransaccion, Instant.now());
        if (anterior != null) {
            LOG.warn("IDEMPOTENCIA [Idempotent Receiver] | {} | duplicado detectado, rechazando",
                    idTransaccion);
            exchange.setProperty("esDuplicada", true);
            exchange.setProperty("motivoRechazo",
                    "Transferencia duplicada: id_transaccion " + idTransaccion + " ya fue procesada");
        } else {
            exchange.setProperty("esDuplicada", false);
        }
    }

    private void limpiarExpirados() {
        Instant ahora = Instant.now();
        procesados.entrySet().removeIf(e -> ahora.minusMillis(ttlMillis).isAfter(e.getValue()));
    }

    public boolean estaProcesado(String idTransaccion) {
        return procesados.containsKey(idTransaccion);
    }
}
