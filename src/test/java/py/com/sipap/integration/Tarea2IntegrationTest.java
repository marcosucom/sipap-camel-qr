package py.com.sipap.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import py.com.sipap.domain.ResultadoTransferencia;
import py.com.sipap.mock.BancoMockStubs;
import py.com.sipap.processor.BancoMockResponseProcessor;
import py.com.sipap.processor.ControlMontoProcessor;
import py.com.sipap.processor.IdempotenciaProcessor;
import py.com.sipap.processor.ValidacionFechaProcessor;
import py.com.sipap.qr.QrFactory;
import py.com.sipap.store.MessageStore;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.*;

@CamelSpringBootTest
@SpringBootTest(properties = {
        "sipap.productores.habilitado=false",
        "sipap.broker.habilitado=false",
        "sipap.mock.habilitado=false"
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Tarea2IntegrationTest {

    private static final String FECHA_HOY = LocalDate.now(ZoneId.of("America/Asuncion"))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

    @Autowired
    private CamelContext camelContext;

    @Autowired
    private ProducerTemplate producerTemplate;

    @BeforeAll
    static void iniciarWireMock() {
        BancoMockStubs.iniciar(9999);
    }

    @AfterAll
    static void detenerWireMock() {
        BancoMockStubs.detener();
    }

    @BeforeEach
    void limpiarStore() {
        MessageStore.getInstancia().limpiar();
    }

    /* ==================================================================
     * 1 – POST válida monto ≤10M → ACEPTADA_PARA_PROCESAMIENTO
     * ================================================================== */

    @Test
    @Order(1)
    void postValidaMontoMenorOIgualA10MAceptada() throws Exception {
        ResultadoTransferencia r = enviarPipeline("TX-T2-001",
                QrFactory.qrItauDinamicoValido());

        assertNotNull(r);
        assertEquals("TX-T2-001", r.getIdTransaccion());
        assertEquals("ACEPTADA_PARA_PROCESAMIENTO", r.getEstado());
    }

    /* ==================================================================
     * 2 – POST monto >10M → RECHAZADA (no encola)
     * ================================================================== */

    @Test
    @Order(2)
    void postMontoMayorA10MRechazada() throws Exception {
        ResultadoTransferencia r = enviarPipeline("TX-T2-002",
                QrFactory.qr("0015", "1234567890", "12", "20000000",
                        "TIENDA ITAU", "ASUNCION", "A1B2", "600"));

        assertNotNull(r);
        assertEquals("TX-T2-002", r.getIdTransaccion());
        assertEquals("RECHAZADA", r.getEstado());
        assertTrue(r.getMensaje().contains("máximo") || r.getMensaje().contains("monto"));
    }

    /* ==================================================================
     * 3 – Consumo con fecha actual → fechaValida = true
     * ================================================================== */

    @Test
    @Order(3)
    void consumoConFechaValidaProcesada() {
        ValidacionFechaProcessor proc = new ValidacionFechaProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-T2-003");
        ex.getMessage().setHeader("idTransaccion", "TX-T2-003");
        ex.getMessage().setHeader("fecha_transaccion", FECHA_HOY);

        proc.process(ex);

        assertTrue(ex.getProperty("fechaValida", Boolean.class));
    }

    /* ==================================================================
     * 4 – Consumo con fecha incorrecta → RECHAZADA_FECHA
     * ================================================================== */

    @Test
    @Order(4)
    void consumoConFechaIncorrectaRechazada() {
        ValidacionFechaProcessor proc = new ValidacionFechaProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-T2-004");
        ex.getMessage().setHeader("idTransaccion", "TX-T2-004");
        ex.getMessage().setHeader("fecha_transaccion", "2020-01-15");

        proc.process(ex);

        assertFalse(ex.getProperty("fechaValida", Boolean.class));
        assertTrue(ex.getProperty("motivoRechazo", String.class).contains("no coincide"));
    }

    /* ==================================================================
     * 5 – Mock exitoso (APROBADO) → PROCESADA
     * ================================================================== */

    @Test
    @Order(5)
    void transferenciaValidaMockAprobadoProcesada() {
        BancoMockResponseProcessor proc = new BancoMockResponseProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-T2-005");
        ex.getMessage().setHeader("CamelHttpResponseCode", 200);
        ex.getMessage().setBody(
                "{\"estado\":\"APROBADO\",\"codigo_respuesta\":\"00\",\"mensaje\":\"Pago procesado\"}");

        proc.process(ex);

        ResultadoTransferencia r = ex.getMessage().getBody(ResultadoTransferencia.class);
        assertNotNull(r);
        assertEquals("TX-T2-005", r.getIdTransaccion());
        assertEquals("PROCESADA", r.getEstado());
    }

    /* ==================================================================
     * 6 – Mock rechazado → RECHAZADA_BANCO  /  Error 500 → ERROR_BANCO
     * ================================================================== */

    @Test
    @Order(6)
    void mockRespuestaRechazadaGeneraRechazadaBanco() {
        BancoMockResponseProcessor proc = new BancoMockResponseProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-T2-006");
        ex.getMessage().setHeader("CamelHttpResponseCode", 200);
        ex.getMessage().setBody(
                "{\"estado\":\"RECHAZADO\",\"codigo_respuesta\":\"51\",\"mensaje\":\"Fondos insuficientes\"}");

        proc.process(ex);

        ResultadoTransferencia r = ex.getMessage().getBody(ResultadoTransferencia.class);
        assertNotNull(r);
        assertEquals("RECHAZADA_BANCO", r.getEstado());
    }

    @Test
    @Order(6)
    void mockError500GeneraErrorBanco() {
        BancoMockResponseProcessor proc = new BancoMockResponseProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-T2-006B");
        ex.getMessage().setHeader("CamelHttpResponseCode", 500);
        ex.getMessage().setBody("{\"estado\":\"ERROR\",\"codigo_respuesta\":\"99\"}");

        proc.process(ex);

        ResultadoTransferencia r = ex.getMessage().getBody(ResultadoTransferencia.class);
        assertNotNull(r);
        assertEquals("ERROR_BANCO", r.getEstado());
    }

    /* ==================================================================
     * 7 – id_transaccion duplicado → DUPLICADA
     * ================================================================== */

    @Test
    @Order(7)
    void idDuplicadoGeneraDuplicada() throws Exception {
        ResultadoTransferencia r1 = enviarPipeline("TX-T2-DUP",
                QrFactory.qrFamiliarDinamicoValido());
        assertEquals("ACEPTADA_PARA_PROCESAMIENTO", r1.getEstado());

        ResultadoTransferencia r2 = enviarPipeline("TX-T2-DUP",
                QrFactory.qrFamiliarDinamicoValido());
        assertNotNull(r2);
        assertEquals("DUPLICADA", r2.getEstado());
    }

    /* ==================================================================
     * 8 – Verificar id_transaccion en Message Store
     * ================================================================== */

    @Test
    @Order(8)
    void verificarIdEnMessageStore() throws Exception {
        enviarPipeline("TX-T2-STORE", QrFactory.qrAtlasEstaticoValido());

        assertTrue(MessageStore.getInstancia().contiene("TX-T2-STORE"));
        MessageStore.Registro reg = MessageStore.getInstancia().consultar("TX-T2-STORE");
        assertNotNull(reg);
        assertEquals("EN_PROCESAMIENTO", reg.getEstado());
        assertNotNull(reg.getTimestamp());
    }

    /* ==================================================================
     * 9 – QR inválido / banco desconocido → RECHAZADA
     * ================================================================== */

    @Test
    @Order(9)
    void bancoDesconocidoRechazada() throws Exception {
        ResultadoTransferencia r = enviarPipeline("TX-T2-009",
                QrFactory.qrBancoDesconocido());
        assertNotNull(r);
        assertEquals("RECHAZADA", r.getEstado());
    }

    @Test
    @Order(9)
    void checksumInvalidoRechazada() throws Exception {
        ResultadoTransferencia r = enviarPipeline("TX-T2-009B",
                QrFactory.qrChecksumInvalido());
        assertNotNull(r);
        assertEquals("RECHAZADA", r.getEstado());
        assertTrue(r.getMensaje().contains("Checksum"));
    }

    @Test
    @Order(9)
    void monedaIncorrectaRechazada() throws Exception {
        ResultadoTransferencia r = enviarPipeline("TX-T2-009C",
                QrFactory.qrMonedaIncorrecta());
        assertNotNull(r);
        assertEquals("RECHAZADA", r.getEstado());
        assertTrue(r.getMensaje().contains("transaction_currency") || r.getMensaje().contains("600"));
    }

    /* ==================================================================
     * 10 – Control de monto (unitario)
     * ================================================================== */

    @Test
    @Order(10)
    void controlMontoRechazaMayorA10M() {
        ControlMontoProcessor proc = new ControlMontoProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-MONTO");
        py.com.sipap.domain.Transferencia t = new py.com.sipap.domain.Transferencia();
        t.setTransactionAmount(15_000_000L);
        ex.getMessage().setBody(t);

        proc.process(ex);

        assertFalse(ex.getProperty("controlMontoValido", Boolean.class));
        assertTrue(ex.getProperty("motivoRechazo", String.class).contains("máximo"));
    }

    @Test
    @Order(10)
    void controlMontoAceptaHasta10M() {
        ControlMontoProcessor proc = new ControlMontoProcessor();
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", "TX-MONTO-OK");
        py.com.sipap.domain.Transferencia t = new py.com.sipap.domain.Transferencia();
        t.setTransactionAmount(10_000_000L);
        ex.getMessage().setBody(t);

        proc.process(ex);

        assertTrue(ex.getProperty("controlMontoValido", Boolean.class));
    }

    /* ==================================================================
     * 11 – Idempotencia (unitario)
     * ================================================================== */

    @Test
    @Order(11)
    void idempotenciaDetectaDuplicada() {
        IdempotenciaProcessor proc = new IdempotenciaProcessor(60);

        DefaultExchange ex1 = new DefaultExchange(camelContext);
        ex1.setProperty("idTransaccion", "TX-IDEM");
        ex1.getMessage().setHeader("idTransaccion", "TX-IDEM");
        proc.process(ex1);
        assertFalse(ex1.getProperty("esDuplicada", Boolean.class));

        DefaultExchange ex2 = new DefaultExchange(camelContext);
        ex2.setProperty("idTransaccion", "TX-IDEM");
        ex2.getMessage().setHeader("idTransaccion", "TX-IDEM");
        proc.process(ex2);
        assertTrue(ex2.getProperty("esDuplicada", Boolean.class));
    }

    /* ==================================================================
     * 12 – WireMock stubs responden correctamente
     * ================================================================== */

    @Test
    @Order(12)
    void wireMockAprobadoOk() throws Exception {
        java.net.http.HttpResponse<String> resp = llamarMock(
                "{\"id_transaccion\":\"TX001\",\"monto\":15000}");
        assertEquals(200, resp.statusCode());
        assertTrue(resp.body().contains("APROBADO"));
    }

    @Test
    @Order(12)
    void wireMockRechazadoCuenta99() throws Exception {
        java.net.http.HttpResponse<String> resp = llamarMock(
                "{\"id_transaccion\":\"TX002\",\"numero_cuenta\":\"99123456\"}");
        assertEquals(200, resp.statusCode());
        assertTrue(resp.body().contains("RECHAZADO"));
    }

    @Test
    @Order(12)
    void wireMockErrorCuenta88() throws Exception {
        java.net.http.HttpResponse<String> resp = llamarMock(
                "{\"id_transaccion\":\"TX003\",\"numero_cuenta\":\"88123456\"}");
        assertEquals(500, resp.statusCode());
    }

    /* ==================================================================
     * Helpers
     * ================================================================== */

    private ResultadoTransferencia enviarPipeline(String idTransaccion, String qr) throws Exception {
        DefaultExchange ex = new DefaultExchange(camelContext);
        ex.setProperty("idTransaccion", idTransaccion);
        ex.getMessage().setHeader("idTransaccion", idTransaccion);
        ex.getMessage().setHeader("fecha_transaccion", FECHA_HOY);
        ex.getMessage().setHeader("qr_original", qr);
        ex.getMessage().setBody(qr);

        producerTemplate.send("direct:pipeline-principal", ex);

        return ex.getMessage().getBody(ResultadoTransferencia.class);
    }

    private java.net.http.HttpResponse<String> llamarMock(String jsonBody) throws Exception {
        java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
        java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create("http://localhost:9999/api/v1/pago"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
    }
}
