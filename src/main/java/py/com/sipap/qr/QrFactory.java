package py.com.sipap.qr;

/**
 * Fábrica de cadenas QR EMVCo/SIP Paraguay en formato TLV (Tag-Length-Value).
 *
 * <p>Genera tanto cadenas válidas como cadenas intencionalmente inválidas para
 * ejercitar las validaciones del mediador. El checksum {@code A1B2} es didáctico
 * y reemplaza temporalmente el CRC real.</p>
 */
public final class QrFactory {

    public static final String GUID_SIP = "py.gov.bcp.sip";
    public static final String CRC_DUMMY_VALIDO = "A1B2";

    public static final String MONEDA_PYG = "600";
    public static final String MCC_DEFAULT = "5731";
    public static final String CIUDAD_DEFAULT = "ASUNCION";

    public static final String POI_ESTATICO = "11";
    public static final String POI_DINAMICO = "12";

    public static final String BANCO_ITAU = "0015";
    public static final String BANCO_ATLAS = "0007";
    public static final String BANCO_FAMILIAR = "0020";
    public static final String BANCO_CONTINENTAL = "0017";
    public static final String BANCO_DESCONOCIDO = "9999";

    private QrFactory() {
    }

    /* ---------------------------------------------------------------- */
    /* Cadenas VÁLIDAS                                                   */
    /* ---------------------------------------------------------------- */

    /** QR dinámico válido hacia ITAU (0015) por G. 15.000. */
    public static String qrItauDinamicoValido() {
        return qr(BANCO_ITAU, "1234567890", POI_DINAMICO, "15000",
                "TIENDA ITAU", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /** QR estático válido hacia ATLAS (0007), sin monto. */
    public static String qrAtlasEstaticoValido() {
        return qr(BANCO_ATLAS, "0987654321", POI_ESTATICO, null,
                "ALMACEN ATLAS", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /** QR dinámico válido hacia FAMILIAR (0020) por G. 250.000. */
    public static String qrFamiliarDinamicoValido() {
        return qr(BANCO_FAMILIAR, "5566778899", POI_DINAMICO, "250000",
                "SUPER FAMILIAR", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /* ---------------------------------------------------------------- */
    /* Cadenas INVÁLIDAS (escenarios de rechazo)                         */
    /* ---------------------------------------------------------------- */

    /** Código de banco no reconocido en el esquema BCP (9999). */
    public static String qrBancoDesconocido() {
        return qr(BANCO_DESCONOCIDO, "1111111111", POI_DINAMICO, "50000",
                "NEGOCIO X", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /** Código reconocido por el BCP (0017 Continental) pero sin consumidor simulado. */
    public static String qrBancoReconocidoSinConsumidor() {
        return qr(BANCO_CONTINENTAL, "2222222222", POI_DINAMICO, "30000",
                "TIENDA CONTINENTAL", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /** QR dinámico sin monto (tag 54 ausente): campo obligatorio ausente. */
    public static String qrCampoObligatorioAusente() {
        return qr(BANCO_ITAU, "1234567890", POI_DINAMICO, null,
                "TIENDA ITAU", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /** Longitud declarada incorrecta: el tag 59 declara 99 pero el valor es menor. */
    public static String qrLongitudIncorrecta() {
        return qrItauDinamicoValido().replace("5911TIENDA ITAU", "5999TIENDA ITAU");
    }

    /** Monto mayor o igual al máximo permitido (10.000.000). */
    public static String qrMontoMaximo() {
        return qr(BANCO_ITAU, "1234567890", POI_DINAMICO, "10000000",
                "TIENDA ITAU", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, MONEDA_PYG);
    }

    /** Checksum distinto de A1B2. */
    public static String qrChecksumInvalido() {
        return qr(BANCO_ITAU, "1234567890", POI_DINAMICO, "15000",
                "TIENDA ITAU", CIUDAD_DEFAULT, "FFFF", MONEDA_PYG);
    }

    /** Moneda distinta de PYG (USD = 840). */
    public static String qrMonedaIncorrecta() {
        return qr(BANCO_ITAU, "1234567890", POI_DINAMICO, "15000",
                "TIENDA ITAU", CIUDAD_DEFAULT, CRC_DUMMY_VALIDO, "840");
    }

    /* ---------------------------------------------------------------- */
    /* Constructor base                                                  */
    /* ---------------------------------------------------------------- */

    /**
     * Construye una cadena TLV completa a partir de los datos del QR.
     *
     * @param banco  código de entidad BCP (sub-tag 01 del Merchant Account Information)
     * @param cuenta número de cuenta (sub-tag 02)
     * @param poi    método de iniciación 11 (estático) o 12 (dinámico)
     * @param monto  monto en guaraníes sin decimales, o {@code null} para omitir el tag 54
     * @param nombre nombre del comercio (tag 59)
     * @param ciudad ciudad del comercio (tag 60)
     * @param crc    checksum didáctico (tag 63)
     * @param moneda código de moneda ISO-4217 (tag 53)
     */
    public static String qr(String banco, String cuenta, String poi, String monto,
                            String nombre, String ciudad, String crc, String moneda) {
        StringBuilder sb = new StringBuilder();

        sb.append(tlv("00", "01"));
        sb.append(tlv("01", poi));

        String bloqueMerchant = tlv("00", GUID_SIP)
                + tlv("01", banco)
                + tlv("02", cuenta);
        sb.append(tlv("32", bloqueMerchant));

        sb.append(tlv("52", MCC_DEFAULT));
        sb.append(tlv("53", moneda));
        if (monto != null) {
            sb.append(tlv("54", monto));
        }
        sb.append(tlv("58", "PY"));
        sb.append(tlv("59", nombre));
        sb.append(tlv("60", ciudad));
        sb.append(tlv("63", crc));

        return sb.toString();
    }

    /** Serializa un campo TLV: TAG(2) + LONGITUD(2) + VALOR. */
    private static String tlv(String tag, String valor) {
        String longitud = String.format("%02d", valor.length());
        return tag + longitud + valor;
    }
}
