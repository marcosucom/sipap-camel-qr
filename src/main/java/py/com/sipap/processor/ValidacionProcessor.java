package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.validation.ValidadorTransferencia;

import java.util.List;

/**
 * Aplica las reglas de negocio sobre el modelo canónico (Message Filter).
 *
 * <p>Si el modelo es válido marca {@code transferenciaValida=true}; en caso
 * contrario marca {@code transferenciaValida=false} y guarda en la propiedad
 * {@code motivoRechazo} el detalle de las reglas incumplidas para su registro
 * en el canal de rechazados.</p>
 */
public class ValidacionProcessor implements Processor {

    private final ValidadorTransferencia validador = new ValidadorTransferencia();

    @Override
    public void process(Exchange exchange) {
        Transferencia transferencia = exchange.getMessage().getBody(Transferencia.class);
        List<String> errores = validador.validar(transferencia);

        if (errores.isEmpty()) {
            exchange.setProperty("transferenciaValida", true);
        } else {
            exchange.setProperty("transferenciaValida", false);
            exchange.setProperty("motivoRechazo", String.join(" | ", errores));
        }
    }
}
