package py.com.sipap.integration;

import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.apache.camel.test.spring.junit5.MockEndpointsAndSkip;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import py.com.sipap.domain.Transferencia;
import py.com.sipap.qr.QrFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de enrutamiento del flujo completo.
 *
 * <p>Los canales de consumidores y rechazados se reemplazan por endpoints mock
 * para verificar únicamente el enrutamiento (Content-Based Router) y el filtrado
 * de mensajes (Message Filter / Dead Letter Channel).</p>
 */
@CamelSpringBootTest
@SpringBootTest(properties = "sipap.productores.habilitado=false")
@MockEndpointsAndSkip("direct:(itau|atlas|familiar|rechazados)")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EnrutamientoIntegrationTest {

    @Autowired
    private CamelContext camelContext;

    @Autowired
    private ProducerTemplate producerTemplate;

    @BeforeEach
    void resetMocks() {
        mock("direct:itau").reset();
        mock("direct:atlas").reset();
        mock("direct:familiar").reset();
        mock("direct:rechazados").reset();
    }

    /**
     * Envía un QR al canal de entrada simulando el identificador de transacción
     * que normalmente genera el productor (Correlation Identifier).
     */
    private void enviar(String qr, String idTransaccion) {
        producerTemplate.send("direct:sipap-in", exchange -> {
            exchange.setProperty("idTransaccion", idTransaccion);
            exchange.getMessage().setBody(qr);
        });
    }

    @Test
    void transferenciaValidaDirigidaAItau() throws Exception {
        MockEndpoint itau = mock("direct:itau");
        MockEndpoint rechazados = mock("direct:rechazados");
        itau.expectedMessageCount(1);
        rechazados.expectedMessageCount(0);

        enviar(QrFactory.qrItauDinamicoValido(), "TX000001");

        itau.assertIsSatisfied();
        rechazados.assertIsSatisfied();
        Transferencia t = itau.getReceivedExchanges().get(0).getIn().getBody(Transferencia.class);
        assertNotNull(t);
        assertEquals("0015", t.getMerchantAccountInformation().getCodigoEntidad());
        assertEquals("12", t.getPointOfInitiationMethod());
        assertEquals(Long.valueOf(15000L), t.getTransactionAmount());
    }

    @Test
    void transferenciaValidaDirigidaAAtlas() throws Exception {
        MockEndpoint atlas = mock("direct:atlas");
        MockEndpoint rechazados = mock("direct:rechazados");
        atlas.expectedMessageCount(1);
        rechazados.expectedMessageCount(0);

        enviar(QrFactory.qrAtlasEstaticoValido(), "TX000002");

        atlas.assertIsSatisfied();
        rechazados.assertIsSatisfied();
        Transferencia t = atlas.getReceivedExchanges().get(0).getIn().getBody(Transferencia.class);
        assertEquals("0007", t.getMerchantAccountInformation().getCodigoEntidad());
    }

    @Test
    void transferenciaValidaDirigidaAFamiliar() throws Exception {
        MockEndpoint familiar = mock("direct:familiar");
        familiar.expectedMessageCount(1);

        enviar(QrFactory.qrFamiliarDinamicoValido(), "TX000003");

        familiar.assertIsSatisfied();
        Transferencia t = familiar.getReceivedExchanges().get(0).getIn().getBody(Transferencia.class);
        assertEquals("0020", t.getMerchantAccountInformation().getCodigoEntidad());
    }

    @Test
    void bancoDestinoDesconocidoEsRechazado() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrBancoDesconocido(), "TX000004");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertNotNull(motivo);
        assertTrue(motivo.contains("enrutamiento no reconocida"));
    }

    @Test
    void bancoReconocidoSinConsumidorEsRechazado() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrBancoReconocidoSinConsumidor(), "TX000005");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertNotNull(motivo);
        assertTrue(motivo.contains("Banco destino no disponible"));
    }

    @Test
    void campoObligatorioAusenteEsRechazado() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrCampoObligatorioAusente(), "TX000006");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertTrue(motivo.contains("monto es obligatorio"));
    }

    @Test
    void longitudIncorrectaEsRechazada() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrLongitudIncorrecta(), "TX000007");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertNotNull(motivo);
        assertTrue(motivo.contains("supera el contenido disponible"));
    }

    @Test
    void montoMayorOMaximoEsRechazado() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrMontoMaximo(), "TX000008");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertTrue(motivo.contains("monto supera el máximo permitido"));
    }

    @Test
    void checksumDiferenteEsRechazado() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrChecksumInvalido(), "TX000009");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertTrue(motivo.contains("Checksum inválido"));
    }

    @Test
    void monedaIncorrectaEsRechazada() throws Exception {
        MockEndpoint rechazados = mock("direct:rechazados");
        rechazados.expectedMessageCount(1);

        enviar(QrFactory.qrMonedaIncorrecta(), "TX000010");

        rechazados.assertIsSatisfied();
        String motivo = rechazados.getReceivedExchanges().get(0)
                .getProperty("motivoRechazo", String.class);
        assertTrue(motivo.contains("transaction_currency debe ser 600"));
    }

    private MockEndpoint mock(String uri) {
        return camelContext.getEndpoint("mock:" + uri, MockEndpoint.class);
    }
}
