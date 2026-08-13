package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import py.com.sipap.domain.MerchantAccountInformation;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.parser.QrTlvParser;

/**
 * Transforma la cadena TLV EMVCo/SIP en el modelo canónico {@link Transferencia}
 * (Message Translator). También expone el {@code codigo_entidad} como header para
 * el enrutamiento por contenido y conserva el identificador de transacción.
 */
public class ParseoProcessor implements Processor {

    private final QrTlvParser parser = new QrTlvParser();

    @Override
    public void process(Exchange exchange) {
        String qr = exchange.getMessage().getBody(String.class);
        Transferencia transferencia = parser.parsear(qr);
        transferencia.setIdTransaccion(exchange.getProperty("idTransaccion", String.class));

        exchange.getMessage().setBody(transferencia);

        MerchantAccountInformation merchant = transferencia.getMerchantAccountInformation();
        if (merchant != null && merchant.getCodigoEntidad() != null) {
            exchange.getMessage().setHeader("codigo_entidad", merchant.getCodigoEntidad());
        }
    }
}
