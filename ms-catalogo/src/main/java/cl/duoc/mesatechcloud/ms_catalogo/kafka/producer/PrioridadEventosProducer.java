package cl.duoc.mesatechcloud.ms_catalogo.kafka.producer;

import cl.duoc.mesatechcloud.ms_catalogo.kafka.config.LogOperacion;
import cl.duoc.mesatechcloud.ms_catalogo.kafka.evento.PrioridadRenombradaEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Publica el cambio de nombre de una prioridad. Key = id de la prioridad. */
@Component
public class PrioridadEventosProducer {

    private static final Logger log = LoggerFactory.getLogger(PrioridadEventosProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    // Jackson 3: java.time.Instant se escribe como texto ISO-8601 UTC (ej: 2026-12-01T05:10:00Z)
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final String topicoRenombradas;

    public PrioridadEventosProducer(KafkaTemplate<String, String> kafkaTemplate,
                                    @Value("${app.kafka.topico.renombradas}") String topicoRenombradas) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicoRenombradas = topicoRenombradas;
    }

    public void publicarRenombrada(Long prioridadId, String nombreAnterior, String nombreNuevo) {
        PrioridadRenombradaEvento evento = new PrioridadRenombradaEvento(
                UUID.randomUUID().toString(), prioridadId, nombreAnterior, nombreNuevo, Instant.now());
        String key = String.valueOf(prioridadId);

        Map<String, String> ctx = new HashMap<>();
        ctx.put("rol", "productor");
        ctx.put("topico", topicoRenombradas);
        ctx.put("key", key);
        ctx.put("eventId", evento.eventId());
        try {
            String json = jsonMapper.writeValueAsString(evento);
            kafkaTemplate.send(topicoRenombradas, key, json).whenComplete((resultado, error) -> {
                Map<String, String> fin = new HashMap<>(ctx);
                if (error == null) {
                    fin.put("particion", String.valueOf(resultado.getRecordMetadata().partition()));
                    fin.put("offset", String.valueOf(resultado.getRecordMetadata().offset()));
                    fin.put("resultado", "ENVIO_CONFIRMADO");
                    LogOperacion.conContexto(fin, () -> log.info("Evento {} confirmado por Kafka", evento.eventId()));
                } else {
                    fin.put("resultado", "ENVIO_FALLIDO");
                    fin.put("motivo", error.getClass().getSimpleName() + ": " + error.getMessage());
                    LogOperacion.conContexto(fin, () -> log.error("No se pudo publicar el evento {}", evento.eventId()));
                }
            });
        } catch (RuntimeException e) {
            Map<String, String> fin = new HashMap<>(ctx);
            fin.put("resultado", "ENVIO_FALLIDO");
            fin.put("motivo", e.getClass().getSimpleName() + ": " + e.getMessage());
            LogOperacion.conContexto(fin, () -> log.error("No se pudo publicar el evento {}", evento.eventId()));
        }
    }
}
