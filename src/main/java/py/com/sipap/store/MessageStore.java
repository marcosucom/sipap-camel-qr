package py.com.sipap.store;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Message Store: almacenamiento local de mensajes procesados para trazabilidad.
 *
 * <p>Cada registro contiene: idTransaccion, estado, body y timestamp.
 * Alcance: local a la JVM (ConcurrentHashMap). Ciclo de vida: durante la
 * ejecución de la aplicación. Limitación: no persiste entre reinicios ni
 * entre instancias múltiples.</p>
 */
public final class MessageStore {

    private static final MessageStore INSTANCIA = new MessageStore();
    private final ConcurrentHashMap<String, Registro> registros = new ConcurrentHashMap<>();

    private MessageStore() {
    }

    public static MessageStore getInstancia() {
        return INSTANCIA;
    }

    public void guardar(String idTransaccion, String estado, Object body, String qrOriginal) {
        registros.put(idTransaccion, new Registro(estado, body, qrOriginal, Instant.now()));
    }

    public Registro consultar(String idTransaccion) {
        return registros.get(idTransaccion);
    }

    public boolean contiene(String idTransaccion) {
        return registros.containsKey(idTransaccion);
    }

    public List<Registro> todos() {
        return new ArrayList<>(registros.values());
    }

    public int cantidad() {
        return registros.size();
    }

    public void limpiar() {
        registros.clear();
    }

    public static class Registro {
        private final String estado;
        private final Object body;
        private final String qrOriginal;
        private final Instant timestamp;

        public Registro(String estado, Object body, String qrOriginal, Instant timestamp) {
            this.estado = estado;
            this.body = body;
            this.qrOriginal = qrOriginal;
            this.timestamp = timestamp;
        }

        public String getEstado() { return estado; }
        public Object getBody() { return body; }
        public String getQrOriginal() { return qrOriginal; }
        public Instant getTimestamp() { return timestamp; }
    }
}
