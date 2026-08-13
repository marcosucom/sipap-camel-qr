package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import py.com.sipap.domain.ResultadoTransferencia;

/**
 * Construye el resultado de una transferencia procesada correctamente,
 * conservando el identificador de transacción (Correlation Identifier).
 */
public class ResultadoProcesadaProcessor implements Processor {

    public static final String ESTADO_PROCESADA = "PROCESADA";

    @Override
    public void process(Exchange exchange) {
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        ResultadoTransferencia resultado = new ResultadoTransferencia(
                idTransaccion, ESTADO_PROCESADA, "Transferencia procesada exitosamente");
        exchange.getMessage().setBody(resultado);
    }
}
