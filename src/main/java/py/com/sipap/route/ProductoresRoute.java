package py.com.sipap.route;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import py.com.sipap.processor.GeneradorIdTransaccionProcessor;
import py.com.sipap.qr.QrFactory;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Productores de transferencias (simulados con {@code timer:}).
 *
 * <p>Generan periódicamente cadenas QR EMVCo/SIP, le asignan el identificador de
 * transacción (Correlation Identifier) y las inyectan en el canal de entrada
 * {@code direct:sipap-in}. Incluye además un productor de mensajes inválidos
 * para evidenciar los rechazos del mediador en tiempo real.</p>
 */
@Component
@ConditionalOnProperty(prefix = "sipap", name = "productores.habilitado",
        havingValue = "true", matchIfMissing = true)
public class ProductoresRoute extends RouteBuilder {

    private static final String[] QRS_INVALIDOS = {
            QrFactory.qrBancoDesconocido(),
            QrFactory.qrLongitudIncorrecta(),
            QrFactory.qrCampoObligatorioAusente(),
            QrFactory.qrMontoMaximo(),
            QrFactory.qrChecksumInvalido(),
            QrFactory.qrMonedaIncorrecta(),
            QrFactory.qrBancoReconocidoSinConsumidor()
    };

    private final AtomicInteger indiceInvalido = new AtomicInteger();

    @Override
    public void configure() {
        from("timer:productor-itau?period=4000&fixedRate=true")
                .routeId("productor-itau")
                .process(new GeneradorIdTransaccionProcessor())
                .setBody(constant(QrFactory.qrItauDinamicoValido()))
                .log(LoggingLevel.INFO,
                        "PRODUCTOR [ITAU] | ${exchangeProperty[idTransaccion]} | QR generado: ${body}")
                .to("direct:sipap-in");

        from("timer:productor-atlas?period=5000&fixedRate=true")
                .routeId("productor-atlas")
                .process(new GeneradorIdTransaccionProcessor())
                .setBody(constant(QrFactory.qrAtlasEstaticoValido()))
                .log(LoggingLevel.INFO,
                        "PRODUCTOR [ATLAS] | ${exchangeProperty[idTransaccion]} | QR generado: ${body}")
                .to("direct:sipap-in");

        from("timer:productor-familiar?period=6000&fixedRate=true")
                .routeId("productor-familiar")
                .process(new GeneradorIdTransaccionProcessor())
                .setBody(constant(QrFactory.qrFamiliarDinamicoValido()))
                .log(LoggingLevel.INFO,
                        "PRODUCTOR [FAMILIAR] | ${exchangeProperty[idTransaccion]} | QR generado: ${body}")
                .to("direct:sipap-in");

        from("timer:productor-invalidos?period=8000&fixedRate=true")
                .routeId("productor-invalidos")
                .process(new GeneradorIdTransaccionProcessor())
                .process(exchange -> {
                    int i = indiceInvalido.getAndIncrement() % QRS_INVALIDOS.length;
                    exchange.getMessage().setBody(QRS_INVALIDOS[i]);
                })
                .log(LoggingLevel.INFO,
                        "PRODUCTOR [INVÁLIDOS] | ${exchangeProperty[idTransaccion]} | QR de prueba generado: ${body}")
                .to("direct:sipap-in");
    }
}
