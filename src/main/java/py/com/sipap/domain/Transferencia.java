package py.com.sipap.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Modelo canónico interno de una transferencia SIP.
 *
 * <p>Este objeto representa la información normalizada que reciben los consumidores
 * (bancos simulados) y NO se utiliza para regenerar el QR. Es el resultado de la
 * transformación (Message Translator) de la cadena TLV EMVCo/SIP Paraguay.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Transferencia {

    /** Identificador de correlación de la transacción (Correlation Identifier). */
    @JsonProperty("id_transaccion")
    private String idTransaccion;

    @JsonProperty("payload_format_indicator")
    private String payloadFormatIndicator;

    @JsonProperty("point_of_initiation_method")
    private String pointOfInitiationMethod;

    @JsonProperty("merchant_account_information")
    private MerchantAccountInformation merchantAccountInformation;

    @JsonProperty("merchant_category_code")
    private String merchantCategoryCode;

    @JsonProperty("transaction_currency")
    private String transactionCurrency;

    @JsonProperty("transaction_amount")
    private Long transactionAmount;

    @JsonProperty("country_code")
    private String countryCode;

    @JsonProperty("merchant_name")
    private String merchantName;

    @JsonProperty("merchant_city")
    private String merchantCity;

    @JsonProperty("crc")
    private String crc;

    public String getIdTransaccion() {
        return idTransaccion;
    }

    public void setIdTransaccion(String idTransaccion) {
        this.idTransaccion = idTransaccion;
    }

    public String getPayloadFormatIndicator() {
        return payloadFormatIndicator;
    }

    public void setPayloadFormatIndicator(String payloadFormatIndicator) {
        this.payloadFormatIndicator = payloadFormatIndicator;
    }

    public String getPointOfInitiationMethod() {
        return pointOfInitiationMethod;
    }

    public void setPointOfInitiationMethod(String pointOfInitiationMethod) {
        this.pointOfInitiationMethod = pointOfInitiationMethod;
    }

    public MerchantAccountInformation getMerchantAccountInformation() {
        return merchantAccountInformation;
    }

    public void setMerchantAccountInformation(MerchantAccountInformation merchantAccountInformation) {
        this.merchantAccountInformation = merchantAccountInformation;
    }

    public String getMerchantCategoryCode() {
        return merchantCategoryCode;
    }

    public void setMerchantCategoryCode(String merchantCategoryCode) {
        this.merchantCategoryCode = merchantCategoryCode;
    }

    public String getTransactionCurrency() {
        return transactionCurrency;
    }

    public void setTransactionCurrency(String transactionCurrency) {
        this.transactionCurrency = transactionCurrency;
    }

    public Long getTransactionAmount() {
        return transactionAmount;
    }

    public void setTransactionAmount(Long transactionAmount) {
        this.transactionAmount = transactionAmount;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public String getMerchantCity() {
        return merchantCity;
    }

    public void setMerchantCity(String merchantCity) {
        this.merchantCity = merchantCity;
    }

    public String getCrc() {
        return crc;
    }

    public void setCrc(String crc) {
        this.crc = crc;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Transferencia that = (Transferencia) o;
        return Objects.equals(idTransaccion, that.idTransaccion)
                && Objects.equals(payloadFormatIndicator, that.payloadFormatIndicator)
                && Objects.equals(pointOfInitiationMethod, that.pointOfInitiationMethod)
                && Objects.equals(merchantAccountInformation, that.merchantAccountInformation)
                && Objects.equals(merchantCategoryCode, that.merchantCategoryCode)
                && Objects.equals(transactionCurrency, that.transactionCurrency)
                && Objects.equals(transactionAmount, that.transactionAmount)
                && Objects.equals(countryCode, that.countryCode)
                && Objects.equals(merchantName, that.merchantName)
                && Objects.equals(merchantCity, that.merchantCity)
                && Objects.equals(crc, that.crc);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idTransaccion, payloadFormatIndicator, pointOfInitiationMethod,
                merchantAccountInformation, merchantCategoryCode, transactionCurrency,
                transactionAmount, countryCode, merchantName, merchantCity, crc);
    }

    @Override
    public String toString() {
        return "Transferencia{"
                + "idTransaccion='" + idTransaccion + '\''
                + ", payloadFormatIndicator='" + payloadFormatIndicator + '\''
                + ", pointOfInitiationMethod='" + pointOfInitiationMethod + '\''
                + ", merchantAccountInformation=" + merchantAccountInformation
                + ", merchantCategoryCode='" + merchantCategoryCode + '\''
                + ", transactionCurrency='" + transactionCurrency + '\''
                + ", transactionAmount=" + transactionAmount
                + ", countryCode='" + countryCode + '\''
                + ", merchantName='" + merchantName + '\''
                + ", merchantCity='" + merchantCity + '\''
                + ", crc='" + crc + '\''
                + '}';
    }
}
