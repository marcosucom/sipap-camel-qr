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
import py.com.sipap.domain.ResultadoTransferencia;
import py.com.sipap.qr.QrFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del formato común de resultado.
 *
 * <p>Aquí los consumidores y el canal de rechazados operan de forma real; solo se
 * captura el canal {@code direct:resultado} para verificar la estructura común
 * {@link ResultadoTransferencia} tanto para mensajes procesados como rechazados.</p>
 */
@CamelSpringBootTest
@SpringBootTest(properties = "sipap.productores.habilitado=false")
@MockEndpointsAndSkip("direct:resultado")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ResultadoIntegrationTest {

    @Autowired
    private CamelContext camelContext;

    @Autowired
    private ProducerTemplate producerTemplate;

    @BeforeEach
    void resetMocks() {
        mock("direct:resultado").reset();
    }

    @Test
    void transferenciaValidaProduceResultadoProcesada() throws Exception {
        MockEndpoint resultado = mock("direct:resultado");
        resultado.expectedMessageCount(1);

        enviar(QrFactory.qrItauDinamicoValido(), "TX000001");

        resultado.assertIsSatisfied();
        ResultadoTransferencia r = resultado.getReceivedExchanges().get(0)
                .getIn().getBody(ResultadoTransferencia.class);
        assertNotNull(r);
        assertEquals("TX000001", r.getIdTransaccion());
        assertEquals("PROCESADA", r.getEstado());
        assertEquals("Transferencia procesada exitosamente", r.getMensaje());
    }

    @Test
    void mensajeRechazadoProduceResultadoRechazada() throws Exception {
        MockEndpoint resultado = mock("direct:resultado");
        resultado.expectedMessageCount(1);

        enviar(QrFactory.qrChecksumInvalido(), "TX000002");

        resultado.assertIsSatisfied();
        ResultadoTransferencia r = resultado.getReceivedExchanges().get(0)
                .getIn().getBody(ResultadoTransferencia.class);
        assertNotNull(r);
        assertEquals("TX000002", r.getIdTransaccion());
        assertEquals("RECHAZADA", r.getEstado());
        assertTrue(r.getMensaje().contains("Checksum inválido"));
    }

    @Test
    void errorDeParsingProduceResultadoRechazada() throws Exception {
        MockEndpoint resultado = mock("direct:resultado");
        resultado.expectedMessageCount(1);

        enviar(QrFactory.qrLongitudIncorrecta(), "TX000003");

        resultado.assertIsSatisfied();
        ResultadoTransferencia r = resultado.getReceivedExchanges().get(0)
                .getIn().getBody(ResultadoTransferencia.class);
        assertEquals("TX000003", r.getIdTransaccion());
        assertEquals("RECHAZADA", r.getEstado());
        assertTrue(r.getMensaje().contains("supera el contenido disponible"));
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

    private MockEndpoint mock(String uri) {
        return camelContext.getEndpoint("mock:" + uri, MockEndpoint.class);
    }
}
