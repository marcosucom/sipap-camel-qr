package py.com.sipap.parser;

import py.com.sipap.domain.MerchantAccountInformation;
import py.com.sipap.domain.Transferencia;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parser de la cadena TLV (Tag-Length-Value) conforme a la estructura EMVCo
 * utilizada por los QR interoperables del SIP de Paraguay.
 *
 * <p>El parser respeta las longitudes declaradas y reconoce los campos anidados
 * dentro de "Merchant Account Information" (IDs 32 a 45), que en el esquema SIP
 * actúa como contenedor de los sub-tags 00 (GUID), 01 (código de entidad) y
 * 02 (número de cuenta).</p>
 */
public class QrTlvParser {

    private static final int MIN_TLV_HEADER = 4;

    /**
     * Interpreta la cadena TLV y produce el modelo canónico {@link Transferencia}.
     *
     * @param qr cadena TLV EMVCo/SIP
     * @return modelo canónico
     * @throws QrTlvException si la estructura TLV es inválida
     */
    public Transferencia parsear(String qr) {
        if (qr == null || qr.isBlank()) {
            throw new QrTlvException("La cadena QR está vacía");
        }

        Map<String, String> campos = parsearTlv(qr, "cadena QR");

        Transferencia transferencia = new Transferencia();
        transferencia.setPayloadFormatIndicator(campos.get("00"));
        transferencia.setPointOfInitiationMethod(campos.get("01"));

        String bloqueMerchant = null;
        String tagBloqueMerchant = null;
        for (int i = 32; i <= 45; i++) {
            String tag = String.format("%02d", i);
            if (campos.containsKey(tag)) {
                bloqueMerchant = campos.get(tag);
                tagBloqueMerchant = tag;
                break;
            }
        }
        if (bloqueMerchant != null) {
            Map<String, String> subCampos = parsearTlv(
                    bloqueMerchant, "Merchant Account Information (tag " + tagBloqueMerchant + ")");
            MerchantAccountInformation merchant = new MerchantAccountInformation();
            merchant.setGloballyUniqueIdentifier(subCampos.get("00"));
            merchant.setCodigoEntidad(subCampos.get("01"));
            merchant.setNumeroCuenta(subCampos.get("02"));
            transferencia.setMerchantAccountInformation(merchant);
        }

        transferencia.setMerchantCategoryCode(campos.get("52"));
        transferencia.setTransactionCurrency(campos.get("53"));

        String monto = campos.get("54");
        if (monto != null) {
            try {
                transferencia.setTransactionAmount(Long.parseLong(monto));
            } catch (NumberFormatException e) {
                throw new QrTlvException("El monto del tag 54 no es numérico: '" + monto + "'", e);
            }
        }

        transferencia.setCountryCode(campos.get("58"));
        transferencia.setMerchantName(campos.get("59"));
        transferencia.setMerchantCity(campos.get("60"));
        transferencia.setCrc(campos.get("63"));

        return transferencia;
    }

    /**
     * Recorre la cadena TLV respetando las longitudes declaradas:
     * TAG (2) + LONGITUD (2) + VALOR (longitud).
     */
    private Map<String, String> parsearTlv(String data, String contexto) {
        Map<String, String> campos = new LinkedHashMap<>();
        int pos = 0;

        while (pos < data.length()) {
            if (data.length() - pos < MIN_TLV_HEADER) {
                throw new QrTlvException(
                        "TLV incompleto en " + contexto + " en la posición " + pos
                                + " (faltan más de 4 caracteres para tag+longitud)");
            }

            String tag = data.substring(pos, pos + 2);
            if (!tag.matches("\\d{2}")) {
                throw new QrTlvException(
                        "Tag no numérico '" + tag + "' en " + contexto + " en la posición " + pos);
            }

            String longitudStr = data.substring(pos + 2, pos + 4);
            if (!longitudStr.matches("\\d{2}")) {
                throw new QrTlvException(
                        "Longitud no numérica '" + longitudStr + "' en " + contexto
                                + " en la posición " + (pos + 2));
            }

            int longitud = Integer.parseInt(longitudStr);
            int inicioValor = pos + MIN_TLV_HEADER;
            if (inicioValor + longitud > data.length()) {
                throw new QrTlvException(
                        "Longitud declarada (" + longitud + ") del tag " + tag
                                + " supera el contenido disponible en " + contexto);
            }

            campos.put(tag, data.substring(inicioValor, inicioValor + longitud));
            pos = inicioValor + longitud;
        }

        return campos;
    }
}
