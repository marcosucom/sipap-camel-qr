package py.com.sipap.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Resultado común que produce cada consumidor (o el canal de rechazados) con el
 * resultado de la transferencia. Tanto los mensajes procesados como los rechazados
 * generan esta misma estructura.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResultadoTransferencia {

    @JsonProperty("id_transaccion")
    private String idTransaccion;

    @JsonProperty("estado")
    private String estado;

    @JsonProperty("mensaje")
    private String mensaje;

    public ResultadoTransferencia() {
    }

    public ResultadoTransferencia(String idTransaccion, String estado, String mensaje) {
        this.idTransaccion = idTransaccion;
        this.estado = estado;
        this.mensaje = mensaje;
    }

    public String getIdTransaccion() {
        return idTransaccion;
    }

    public void setIdTransaccion(String idTransaccion) {
        this.idTransaccion = idTransaccion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ResultadoTransferencia that = (ResultadoTransferencia) o;
        return Objects.equals(idTransaccion, that.idTransaccion)
                && Objects.equals(estado, that.estado)
                && Objects.equals(mensaje, that.mensaje);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idTransaccion, estado, mensaje);
    }

    @Override
    public String toString() {
        return "ResultadoTransferencia{"
                + "idTransaccion='" + idTransaccion + '\''
                + ", estado='" + estado + '\''
                + ", mensaje='" + mensaje + '\''
                + '}';
    }
}
