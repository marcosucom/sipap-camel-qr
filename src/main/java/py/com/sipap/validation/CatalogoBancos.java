package py.com.sipap.validation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Catálogo de códigos de enrutamiento interno asignados por el BCP a las entidades
 * financieras del sistema SIPAP. Los códigos reconocidos pasan la validación de
 * "información de enrutamiento"; solo los bancos simulados (ITAU, ATLAS y FAMILIAR)
 * cuentan con un consumidor dentro del flujo.
 */
public final class CatalogoBancos {

    public static final String ITAU = "0015";
    public static final String CONTINENTAL = "0017";
    public static final String SUDAMERIS = "0021";
    public static final String ATLAS = "0007";
    public static final String GNB = "0014";
    public static final String UENO = "0024";
    public static final String FAMILIAR = "0020";
    public static final String EMPES = "0900";

    private static final Map<String, String> NOMBRES = new LinkedHashMap<>();

    static {
        NOMBRES.put(ITAU, "Banco Itaú Paraguay");
        NOMBRES.put(CONTINENTAL, "Banco Continental");
        NOMBRES.put(SUDAMERIS, "Sudameris Banco");
        NOMBRES.put(ATLAS, "Banco Atlas");
        NOMBRES.put(GNB, "Banco GNB Paraguay");
        NOMBRES.put(UENO, "ueno bank");
        NOMBRES.put(FAMILIAR, "Banco Familiar");
        NOMBRES.put(EMPES, "Billeteras / EMPEs");
    }

    private CatalogoBancos() {
    }

    /** Indica si el código pertenece al esquema de enrutamiento del BCP. */
    public static boolean esCodigoReconocido(String codigo) {
        return codigo != null && NOMBRES.containsKey(codigo);
    }

    /** Nombre de la entidad asociada al código (o "DESCONOCIDO"). */
    public static String nombreDe(String codigo) {
        return NOMBRES.getOrDefault(codigo, "DESCONOCIDO");
    }
}
