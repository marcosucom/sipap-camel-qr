package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import py.com.sipap.domain.ResultadoTransferencia;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.store.MessageStore;

/**
 * Message Store: almacena cada transferencia procesada para trazabilidad y auditoría.
 *
 * <p>Registra el modelo canónico, el estado y el timestamp en un ConcurrentHashMap local.
 * Permite consultas por idTransaccion para verificación de duplicados y auditoría.</p>
 */
public class AuditoriaStoreProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaStoreProcessor.class);

    @Override
    public void process(Exchange exchange) {
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        if (idTransaccion == null) {
            idTransaccion = exchange.getMessage().getHeader("idTransaccion", String.class);
        }

        Object body = exchange.getMessage().getBody();
        String estado = "RECIBIDA";

        if (body instanceof ResultadoTransferencia r) {
            estado = r.getEstado();
        } else if (body instanceof Transferencia) {
            estado = "EN_PROCESAMIENTO";
        }

        String qr = exchange.getMessage().getHeader("qr_original", String.class);

        MessageStore.getInstancia().guardar(idTransaccion, estado, body, qr);
        LOG.info("AUDITORIA STORE [Message Store] | {} | estado: {} | registrada",
                idTransaccion, estado);
    }
}
