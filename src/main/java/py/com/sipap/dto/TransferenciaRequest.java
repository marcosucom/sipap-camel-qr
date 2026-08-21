package py.com.sipap.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO de entrada para la API REST de transferencias SIPAP.
 * Representa el contrato JSON que recibe el endpoint POST.
 */
public class TransferenciaRequest {

    @JsonProperty("id_transaccion")
    private String idTransaccion;

    @JsonProperty("fecha_transaccion")
    private String fechaTransaccion;

    @JsonProperty("qr")
    private String qr;

    @JsonProperty("monto")
    private String monto;

    public TransferenciaRequest() {
    }

    public TransferenciaRequest(String idTransaccion, String fechaTransaccion, String qr, String monto) {
        this.idTransaccion = idTransaccion;
        this.fechaTransaccion = fechaTransaccion;
        this.qr = qr;
        this.monto = monto;
    }

    public String getIdTransaccion() {
        return idTransaccion;
    }

    public void setIdTransaccion(String idTransaccion) {
        this.idTransaccion = idTransaccion;
    }

    public String getFechaTransaccion() {
        return fechaTransaccion;
    }

    public void setFechaTransaccion(String fechaTransaccion) {
        this.fechaTransaccion = fechaTransaccion;
    }

    public String getQr() {
        return qr;
    }

    public void setQr(String qr) {
        this.qr = qr;
    }

    public String getMonto() {
        return monto;
    }

    public void setMonto(String monto) {
        this.monto = monto;
    }
}
