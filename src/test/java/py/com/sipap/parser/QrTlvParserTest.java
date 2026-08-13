package py.com.sipap.parser;

import org.junit.jupiter.api.Test;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.qr.QrFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QrTlvParserTest {

    private final QrTlvParser parser = new QrTlvParser();

    @Test
    void parseaQrDinamicoValidoDeItau() {
        Transferencia t = parser.parsear(QrFactory.qrItauDinamicoValido());

        assertEquals("01", t.getPayloadFormatIndicator());
        assertEquals("12", t.getPointOfInitiationMethod());
        assertEquals("py.gov.bcp.sip", t.getMerchantAccountInformation().getGloballyUniqueIdentifier());
        assertEquals("0015", t.getMerchantAccountInformation().getCodigoEntidad());
        assertEquals("1234567890", t.getMerchantAccountInformation().getNumeroCuenta());
        assertEquals("5731", t.getMerchantCategoryCode());
        assertEquals("600", t.getTransactionCurrency());
        assertEquals(Long.valueOf(15000L), t.getTransactionAmount());
        assertEquals("PY", t.getCountryCode());
        assertEquals("TIENDA ITAU", t.getMerchantName());
        assertEquals("ASUNCION", t.getMerchantCity());
        assertEquals("A1B2", t.getCrc());
    }

    @Test
    void parseaQrEstaticoDeAtlasSinMonto() {
        Transferencia t = parser.parsear(QrFactory.qrAtlasEstaticoValido());

        assertEquals("11", t.getPointOfInitiationMethod());
        assertEquals("0007", t.getMerchantAccountInformation().getCodigoEntidad());
        assertEquals("0987654321", t.getMerchantAccountInformation().getNumeroCuenta());
        assertNull(t.getTransactionAmount());
    }

    @Test
    void parseaQrDeFamiliar() {
        Transferencia t = parser.parsear(QrFactory.qrFamiliarDinamicoValido());

        assertEquals("0020", t.getMerchantAccountInformation().getCodigoEntidad());
        assertEquals(Long.valueOf(250000L), t.getTransactionAmount());
    }

    @Test
    void longitudDeclaradaMayorAlContenidoLanzaExcepcion() {
        assertThrows(QrTlvException.class, () -> parser.parsear(QrFactory.qrLongitudIncorrecta()));
    }

    @Test
    void cadenaVaciaLanzaExcepcion() {
        assertThrows(QrTlvException.class, () -> parser.parsear(""));
        assertThrows(QrTlvException.class, () -> parser.parsear(null));
    }

    @Test
    void tlvIncompletoLanzaExcepcion() {
        assertThrows(QrTlvException.class, () -> parser.parsear("0002010102"));
    }

    @Test
    void tagNoNumericoLanzaExcepcion() {
        assertThrows(QrTlvException.class, () -> parser.parsear("XX0201"));
    }

    @Test
    void longitudNoNumericaLanzaExcepcion() {
        assertThrows(QrTlvException.class, () -> parser.parsear("00AB01"));
    }

    @Test
    void montoNoNumericoLanzaExcepcion() {
        assertThrows(QrTlvException.class,
                () -> parser.parsear(QrFactory.qr("0015", "1234567890", "12", "AB123",
                        "TIENDA ITAU", "ASUNCION", "A1B2", "600")));
    }
}
