package py.com.sipap.mock;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.Options;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

/**
 * Configuración del banco mock using WireMock.
 *
 * <p>Simula el endpoint REST de un banco que recibe pagos/transferencias.
 * Expone POST /api/v1/pago con respuestas parametrizables:
 * - APROBADO (código 00) para transferencias normales
 * - RECHAZADO (código 51) para cuentas que empiezan con "99"
 * - Error 500 para cuentas que empiezan con "88"</p>
 */
public class BancoMockStubs {

    private static final Logger LOG = LoggerFactory.getLogger(BancoMockStubs.class);
    private static WireMockServer wireMockServer;

    public static void iniciar(int port) {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            return;
        }
        wireMockServer = new WireMockServer(port);
        wireMockServer.start();
        WireMock.configureFor("localhost", port);
        configurarStubs();
        LOG.info("BANCO MOCK INICIADO en puerto {}", port);
    }

    public static void detener() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            wireMockServer.stop();
            LOG.info("BANCO MOCK DETENIDO");
        }
    }

    public static int getPuerto() {
        return wireMockServer != null ? wireMockServer.port() : 9999;
    }

    private static void configurarStubs() {
        stubFor(post(urlEqualTo("/api/v1/pago"))
                .withHeader("Content-Type", containing("application/json"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"estado\":\"APROBADO\",\"codigo_respuesta\":\"00\",\"mensaje\":\"Pago procesado exitosamente\"}")));

        stubFor(post(urlEqualTo("/api/v1/pago"))
                .withRequestBody(containing("\"numero_cuenta\":\"99"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"estado\":\"RECHAZADO\",\"codigo_respuesta\":\"51\",\"mensaje\":\"Fondos insuficientes\"}")));

        stubFor(post(urlEqualTo("/api/v1/pago"))
                .withRequestBody(containing("\"numero_cuenta\":\"88"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"estado\":\"ERROR\",\"codigo_respuesta\":\"99\",\"mensaje\":\"Error interno del banco\"}")));
    }
}
