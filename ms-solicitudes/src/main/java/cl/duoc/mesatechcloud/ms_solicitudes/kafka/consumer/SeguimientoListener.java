package cl.duoc.mesatechcloud.ms_solicitudes.kafka.consumer;

import cl.duoc.mesatechcloud.ms_solicitudes.kafka.config.LogOperacion;
import cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento.SolicitudCreadaEvento;
import cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento.SolicitudEstadoEvento;
import cl.duoc.mesatechcloud.ms_solicitudes.service.SeguimientoService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Consumidores de Solicitudes. Reciben el DTO tipado y @Valid lo valida ANTES de llegar al metodo:
 * si no cumple el contrato, el metodo no se ejecuta y KafkaConfig registra el rechazo (campo y motivo).
 */
@Component
public class SeguimientoListener {

    private static final Logger log = LoggerFactory.getLogger(SeguimientoListener.class);

    private final SeguimientoService seguimientoService;
    private final long demoraMs;

    public SeguimientoListener(SeguimientoService seguimientoService,
                               @Value("${app.kafka.demora-ms:0}") long demoraMs) {
        this.seguimientoService = seguimientoService;
        this.demoraMs = demoraMs;
    }

    @KafkaListener(id = "seguimiento-creadas",
            topics = "${app.kafka.topico.creadas}",
            groupId = "${app.kafka.grupo.creadas}",
            concurrency = "${app.kafka.concurrency:3}")
    public void solicitudCreada(@Payload @Valid SolicitudCreadaEvento evento,
                                @Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
                                @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                                @Header(KafkaHeaders.OFFSET) long offset,
                                @Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key,
                                @Header(name = KafkaHeaders.GROUP_ID, required = false) String grupo) {
        simularCarga();
        Map<String, String> ctx = contexto(grupo, topico, particion, offset, key, evento.eventId());
        seguimientoService.registrarAtencion(evento, topico, particion, offset).ifPresentOrElse(
                guardado -> {
                    ctx.put("resultado", "GUARDADO_" + guardado.getTipoAtencion());
                    LogOperacion.conContexto(ctx, () -> log.info("Solicitud {} registrada para atencion {}",
                            evento.solicitudId(), guardado.getTipoAtencion()));
                },
                () -> {
                    ctx.put("resultado", "DUPLICADO_OMITIDO");
                    LogOperacion.conContexto(ctx, () -> log.info("Evento ya procesado, no se repite la escritura"));
                });
    }

    @KafkaListener(id = "seguimiento-estados",
            topics = "${app.kafka.topico.estados}",
            groupId = "${app.kafka.grupo.estados}",
            concurrency = "${app.kafka.concurrency:3}")
    public void cambioEstado(@Payload @Valid SolicitudEstadoEvento evento,
                             @Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
                             @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                             @Header(KafkaHeaders.OFFSET) long offset,
                             @Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key,
                             @Header(name = KafkaHeaders.GROUP_ID, required = false) String grupo) {
        simularCarga();
        Map<String, String> ctx = contexto(grupo, topico, particion, offset, key, evento.eventId());
        seguimientoService.registrarCambioEstado(evento, topico, particion, offset).ifPresentOrElse(
                guardado -> {
                    ctx.put("resultado", "GUARDADO_" + guardado.getEstadoSeguimiento());
                    LogOperacion.conContexto(ctx, () -> log.info("Solicitud {} paso de {} a {}: {}",
                            evento.solicitudId(), evento.estadoAnterior(), evento.estadoNuevo(),
                            guardado.getEstadoSeguimiento()));
                },
                () -> {
                    ctx.put("resultado", "DUPLICADO_OMITIDO");
                    LogOperacion.conContexto(ctx, () -> log.info("Evento ya procesado, no se repite la escritura"));
                });
    }

    private Map<String, String> contexto(String grupo, String topico, int particion, long offset,
                                         String key, String eventId) {
        Map<String, String> ctx = new HashMap<>();
        ctx.put("rol", "consumidor");
        ctx.put("grupo", grupo);
        ctx.put("topico", topico);
        ctx.put("particion", String.valueOf(particion));
        ctx.put("offset", String.valueOf(offset));
        ctx.put("key", key);
        ctx.put("eventId", eventId);
        return ctx;
    }

    /** Solo para reproducir el incidente de consumer lag (KAFKA_DEMORA_MS > 0). En operacion normal vale 0. */
    private void simularCarga() {
        if (demoraMs > 0) {
            try {
                Thread.sleep(demoraMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
