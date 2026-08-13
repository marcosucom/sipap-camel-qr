package py.com.sipap;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.CamelContext;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import py.com.sipap.domain.MerchantAccountInformation;
import py.com.sipap.domain.ResultadoTransferencia;
import py.com.sipap.domain.Transferencia;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de arranque del contexto Spring Boot y del modelo canónico JSON.
 */
@CamelSpringBootTest
@SpringBootTest(properties = "sipap.productores.habilitado=false")
class SipapApplicationTest {

    @Autowired
    private CamelContext camelContext;

    @Test
    void contextoIniciaConLasRutasEsperadas() {
        assertNotNull(camelContext);
        List<String> routeIds = List.of(
                "receptor-sipap",
                "auditoria-wiretap",
                "parseo-tlv",
                "validacion-filtro",
                "enrutamiento-content-based-router",
                "consumidor-itau",
                "consumidor-atlas",
                "consumidor-familiar",
                "rechazados-dead-letter",
                "formateador-resultado");
        for (String routeId : routeIds) {
            assertNotNull(camelContext.getRoute(routeId), "Ruta no encontrada: " + routeId);
        }
    }

    @Test
    void modeloCanonicoSeSerializaConNombresDeLaConsigna() throws Exception {
        Transferencia t = new Transferencia();
        t.setIdTransaccion("TX000001");
        t.setPayloadFormatIndicator("01");
        t.setPointOfInitiationMethod("11");
        MerchantAccountInformation merchant = new MerchantAccountInformation();
        merchant.setGloballyUniqueIdentifier("py.gov.bcp.sip");
        merchant.setCodigoEntidad("0015");
        merchant.setNumeroCuenta("1234567890");
        t.setMerchantAccountInformation(merchant);
        t.setMerchantCategoryCode("5731");
        t.setTransactionCurrency("600");
        t.setTransactionAmount(15000L);
        t.setCountryCode("PY");
        t.setMerchantName("TIENDA EJEMPLO");
        t.setMerchantCity("ASUNCION");
        t.setCrc("A1B2");

        Map<String, Object> json = new ObjectMapper().convertValue(t, Map.class);

        assertEquals("01", json.get("payload_format_indicator"));
        assertEquals("11", json.get("point_of_initiation_method"));
        assertEquals("600", json.get("transaction_currency"));
        assertEquals(15000L, ((Number) json.get("transaction_amount")).longValue());
        assertEquals("A1B2", json.get("crc"));
        assertEquals("TX000001", json.get("id_transaccion"));

        @SuppressWarnings("unchecked")
        Map<String, Object> merchantJson = (Map<String, Object>) json.get("merchant_account_information");
        assertEquals("py.gov.bcp.sip", merchantJson.get("globally_unique_identifier"));
        assertEquals("0015", merchantJson.get("codigo_entidad"));
        assertEquals("1234567890", merchantJson.get("numero_cuenta"));
    }

    @Test
    void resultadoSeSerializaEnFormatoComun() throws Exception {
        ResultadoTransferencia r = new ResultadoTransferencia("TX000001", "PROCESADA",
                "Transferencia procesada exitosamente");

        Map<String, Object> json = new ObjectMapper().convertValue(r, Map.class);

        assertEquals("TX000001", json.get("id_transaccion"));
        assertEquals("PROCESADA", json.get("estado"));
        assertTrue(json.get("mensaje").toString().contains("exitosamente"));
    }
}
