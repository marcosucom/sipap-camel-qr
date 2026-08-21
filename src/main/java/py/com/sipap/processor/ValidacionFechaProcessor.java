package py.com.sipap.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Validación de fecha en el consumidor bancario.
 *
 * <p>Compara la fecha_transaccion con la fecha actual (zona horaria America/Asuncion).
 * Si no coincide, rechaza la transferencia con estado RECHAZADA_FECHA.</p>
 */
public class ValidacionFechaProcessor implements Processor {

    private static final Logger LOG = LoggerFactory.getLogger(ValidacionFechaProcessor.class);
    public static final ZoneId ZONA_ASUNCION = ZoneId.of("America/Asuncion");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public void process(Exchange exchange) {
        String fechaTransaccion = exchange.getMessage().getHeader("fecha_transaccion", String.class);
        String idTransaccion = exchange.getProperty("idTransaccion", String.class);
        if (idTransaccion == null) {
            idTransaccion = exchange.getMessage().getHeader("idTransaccion", String.class);
        }

        String fechaHoy = LocalDate.now(ZONA_ASUNCION).format(FORMATO);

        if (fechaTransaccion == null || fechaTransaccion.isBlank()) {
            LOG.warn("VALIDACION FECHA | {} | fecha_transaccion ausente, rechazando", idTransaccion);
            exchange.setProperty("fechaValida", false);
            exchange.setProperty("motivoRechazo", "fecha_transaccion ausente");
            return;
        }

        try {
            LocalDate fechaMsg = LocalDate.parse(fechaTransaccion, FORMATO);
            LocalDate fechaActual = LocalDate.now(ZONA_ASUNCION);

            if (fechaMsg.equals(fechaActual)) {
                exchange.setProperty("fechaValida", true);
            } else {
                LOG.warn("VALIDACION FECHA | {} | fecha {} no coincide con fecha actual {}",
                        idTransaccion, fechaTransaccion, fechaHoy);
                exchange.setProperty("fechaValida", false);
                exchange.setProperty("motivoRechazo",
                        "La fecha de transacción " + fechaTransaccion
                                + " no coincide con la fecha actual " + fechaHoy);
            }
        } catch (DateTimeParseException e) {
            LOG.warn("VALIDACION FECHA | {} | formato de fecha invalido: {}", idTransaccion, fechaTransaccion);
            exchange.setProperty("fechaValida", false);
            exchange.setProperty("motivoRechazo",
                    "Formato de fecha inválido: " + fechaTransaccion + " (se esperaba yyyy-MM-dd)");
        }
    }
}
