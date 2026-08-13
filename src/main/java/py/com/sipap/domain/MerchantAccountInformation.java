package py.com.sipap.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Información anidada de "Merchant Account Information" (IDs 32 a 45 del QR EMVCo).
 *
 * <p>En el esquema SIP de Paraguay el bloque principal actúa como contenedor de tres
 * sub-tags obligatorios:</p>
 * <ul>
 *   <li>00: Globally Unique Identifier (dominio invertido del BCP: {@code py.gov.bcp.sip}).</li>
 *   <li>01: Código de la entidad / banco asignado por el BCP.</li>
 *   <li>02: Número de cuenta bancaria del beneficiario.</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MerchantAccountInformation {

    @JsonProperty("globally_unique_identifier")
    private String globallyUniqueIdentifier;

    @JsonProperty("codigo_entidad")
    private String codigoEntidad;

    @JsonProperty("numero_cuenta")
    private String numeroCuenta;

    public String getGloballyUniqueIdentifier() {
        return globallyUniqueIdentifier;
    }

    public void setGloballyUniqueIdentifier(String globallyUniqueIdentifier) {
        this.globallyUniqueIdentifier = globallyUniqueIdentifier;
    }

    public String getCodigoEntidad() {
        return codigoEntidad;
    }

    public void setCodigoEntidad(String codigoEntidad) {
        this.codigoEntidad = codigoEntidad;
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public void setNumeroCuenta(String numeroCuenta) {
        this.numeroCuenta = numeroCuenta;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MerchantAccountInformation that = (MerchantAccountInformation) o;
        return Objects.equals(globallyUniqueIdentifier, that.globallyUniqueIdentifier)
                && Objects.equals(codigoEntidad, that.codigoEntidad)
                && Objects.equals(numeroCuenta, that.numeroCuenta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(globallyUniqueIdentifier, codigoEntidad, numeroCuenta);
    }

    @Override
    public String toString() {
        return "MerchantAccountInformation{"
                + "globallyUniqueIdentifier='" + globallyUniqueIdentifier + '\''
                + ", codigoEntidad='" + codigoEntidad + '\''
                + ", numeroCuenta='" + numeroCuenta + '\''
                + '}';
    }
}
