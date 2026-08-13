package py.com.sipap.parser;

/**
 * Error de parsing de la cadena TLV EMVCo/SIP. Se lanza cuando la estructura
 * TAG-LONGITUD-VALOR es inválida (longitud declarada mayor al contenido,
 * tags/longitudes no numéricos, cadena vacía, etc.).
 */
public class QrTlvException extends RuntimeException {

    public QrTlvException(String message) {
        super(message);
    }

    public QrTlvException(String message, Throwable cause) {
        super(message, cause);
    }
}
