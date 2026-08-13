package py.com.sipap.validation;

import py.com.sipap.domain.MerchantAccountInformation;
import py.com.sipap.domain.Transferencia;

import java.util.ArrayList;
import java.util.List;

/**
 * Validador del modelo canónico {@link Transferencia}.
 *
 * <p>Reglas aplicadas (Message Filter):</p>
 * <ul>
 *   <li>Presencia de campos obligatorios.</li>
 *   <li>payload_format_indicator igual a 01.</li>
 *   <li>point_of_initiation_method 11 (estático) o 12 (dinámico).</li>
 *   <li>Merchant Account Information con GUID {@code py.gov.bcp.sip}, código de
 *       entidad reconocido por el BCP y número de cuenta presente.</li>
 *   <li>Moneda 600 (PYG).</li>
 *   <li>Monto obligatorio y positivo en QR dinámico; máximo permitido 9.999.999.</li>
 *   <li>Checksum dummy igual a A1B2.</li>
 * </ul>
 */
public class ValidadorTransferencia {

    public static final long MONTO_MAXIMO = 10_000_000L;
    public static final String CRC_ESPERADO = "A1B2";
    public static final String MONEDA_PYG = "600";
    public static final String GUID_ESPERADO = "py.gov.bcp.sip";
    public static final String PAYLOAD_ESPERADO = "01";

    /** Devuelve la lista de motivos de rechazo (vacía si la transferencia es válida). */
    public List<String> validar(Transferencia t) {
        List<String> errores = new ArrayList<>();
        if (t == null) {
            errores.add("Modelo canónico ausente (no se pudo interpretar el QR)");
            return errores;
        }

        validarPayload(t, errores);
        validarMetodoIniciacion(t, errores);
        validarMerchantAccount(t, errores);
        validarObligatorio("merchant_category_code", t.getMerchantCategoryCode(), errores);
        validarMoneda(t, errores);
        validarMonto(t, errores);
        validarObligatorio("country_code", t.getCountryCode(), errores);
        validarObligatorio("merchant_name", t.getMerchantName(), errores);
        validarCrc(t, errores);

        return errores;
    }

    private void validarPayload(Transferencia t, List<String> errores) {
        String valor = t.getPayloadFormatIndicator();
        if (valor == null) {
            errores.add("Campo obligatorio ausente: payload_format_indicator");
        } else if (!PAYLOAD_ESPERADO.equals(valor)) {
            errores.add("payload_format_indicator debe ser 01 (recibido: " + valor + ")");
        }
    }

    private void validarMetodoIniciacion(Transferencia t, List<String> errores) {
        String valor = t.getPointOfInitiationMethod();
        if (valor == null) {
            errores.add("Campo obligatorio ausente: point_of_initiation_method");
        } else if (!"11".equals(valor) && !"12".equals(valor)) {
            errores.add("point_of_initiation_method debe ser 11 (estático) o 12 (dinámico), "
                    + "recibido: " + valor);
        }
    }

    private void validarMerchantAccount(Transferencia t, List<String> errores) {
        MerchantAccountInformation merchant = t.getMerchantAccountInformation();
        if (merchant == null) {
            errores.add("Merchant Account Information ausente (tags 32 a 45)");
            return;
        }
        if (!GUID_ESPERADO.equals(merchant.getGloballyUniqueIdentifier())) {
            errores.add("globally_unique_identifier debe ser " + GUID_ESPERADO
                    + " (recibido: " + merchant.getGloballyUniqueIdentifier() + ")");
        }
        String codigo = merchant.getCodigoEntidad();
        if (codigo == null || codigo.isBlank()) {
            errores.add("Campo obligatorio ausente: codigo_entidad");
        } else if (!CatalogoBancos.esCodigoReconocido(codigo)) {
            errores.add("Información de enrutamiento no reconocida: código " + codigo);
        }
        if (merchant.getNumeroCuenta() == null || merchant.getNumeroCuenta().isBlank()) {
            errores.add("Campo obligatorio ausente: numero_cuenta");
        }
    }

    private void validarMoneda(Transferencia t, List<String> errores) {
        String moneda = t.getTransactionCurrency();
        if (moneda == null) {
            errores.add("Campo obligatorio ausente: transaction_currency");
        } else if (!MONEDA_PYG.equals(moneda)) {
            errores.add("transaction_currency debe ser 600 (PYG), recibido: " + moneda);
        }
    }

    private void validarMonto(Transferencia t, List<String> errores) {
        Long monto = t.getTransactionAmount();
        boolean dinamico = "12".equals(t.getPointOfInitiationMethod());

        if (dinamico && monto == null) {
            errores.add("El monto es obligatorio en un QR dinámico (tag 54 ausente)");
            return;
        }
        if (monto != null) {
            if (monto <= 0) {
                errores.add("El monto debe ser positivo (recibido: " + monto + ")");
            }
            if (monto >= MONTO_MAXIMO) {
                errores.add("El monto supera el máximo permitido (" + MONTO_MAXIMO + ")");
            }
        }
    }

    private void validarCrc(Transferencia t, List<String> errores) {
        String crc = t.getCrc();
        if (crc == null) {
            errores.add("Campo obligatorio ausente: crc (tag 63)");
        } else if (!CRC_ESPERADO.equals(crc)) {
            errores.add("Checksum inválido: se esperaba " + CRC_ESPERADO + " (recibido: " + crc + ")");
        }
    }

    private void validarObligatorio(String campo, String valor, List<String> errores) {
        if (valor == null || valor.isBlank()) {
            errores.add("Campo obligatorio ausente: " + campo);
        }
    }
}
