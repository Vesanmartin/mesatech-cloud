package cl.duoc.mesatechcloud.ms_catalogo.kafka.consumer;

import cl.duoc.mesatechcloud.ms_catalogo.kafka.config.LogOperacion;
import cl.duoc.mesatechcloud.ms_catalogo.kafka.evento.PrioridadRenombradaEvento;
import cl.duoc.mesatechcloud.ms_catalogo.service.AuditoriaPrioridadService;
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

/** Consumidor de prioridades.renombradas: recibe el DTO tipado, validado con @Valid antes de aplicar la regla. */
@Component
public class AuditoriaPrioridadListener {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaPrioridadListener.class);

    private final AuditoriaPrioridadService auditoriaService;
    private final long demoraMs;

    public AuditoriaPrioridadListener(AuditoriaPrioridadService auditoriaService,
                                      @Value("${app.kafka.demora-ms:0}") long demoraMs) {
        this.auditoriaService = auditoriaService;
        this.demoraMs = demoraMs;
    }

    @KafkaListener(id = "auditoria-prioridades",
            topics = "${app.kafka.topico.renombradas}",
            groupId = "${app.kafka.grupo.renombradas}",
            concurrency = "${app.kafka.concurrency:3}")
    public void prioridadRenombrada(@Payload @Valid PrioridadRenombradaEvento evento,
                                    @Header(KafkaHeaders.RECEIVED_TOPIC) String topico,
                                    @Header(KafkaHeaders.RECEIVED_PARTITION) int particion,
                                    @Header(KafkaHeaders.OFFSET) long offset,
                                    @Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key,
                                    @Header(name = KafkaHeaders.GROUP_ID, required = false) String grupo) {
        if (demoraMs > 0) {
            try {
                Thread.sleep(demoraMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        Map<String, String> ctx = new HashMap<>();
        ctx.put("rol", "consumidor");
        ctx.put("grupo", grupo);
        ctx.put("topico", topico);
        ctx.put("particion", String.valueOf(particion));
        ctx.put("offset", String.valueOf(offset));
        ctx.put("key", key);
        ctx.put("eventId", evento.eventId());

        auditoriaService.registrar(evento, topico, particion, offset).ifPresentOrElse(
                guardado -> {
                    ctx.put("resultado", "GUARDADO_" + guardado.getResultadoRevision());
                    LogOperacion.conContexto(ctx, () -> log.info("Prioridad {} renombrada '{}' -> '{}': {}",
                            evento.prioridadId(), evento.nombreAnterior(), evento.nombreNuevo(),
                            guardado.getResultadoRevision()));
                },
                () -> {
                    ctx.put("resultado", "DUPLICADO_OMITIDO");
                    LogOperacion.conContexto(ctx, () -> log.info("Evento ya procesado, no se repite la escritura"));
                });
    }
}
