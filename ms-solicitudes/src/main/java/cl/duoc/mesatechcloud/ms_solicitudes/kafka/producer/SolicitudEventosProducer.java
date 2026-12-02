package cl.duoc.mesatechcloud.ms_solicitudes.kafka.producer;

import cl.duoc.mesatechcloud.ms_solicitudes.kafka.config.LogOperacion;
import cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento.SolicitudCreadaEvento;
import cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento.SolicitudEstadoEvento;
import cl.duoc.mesatechcloud.ms_solicitudes.model.Estado;
import cl.duoc.mesatechcloud.ms_solicitudes.model.Solicitud;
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

/**
 * Publica los hechos de negocio de Solicitudes. La key es siempre el id de la solicitud:
 * creacion y cambios de estado de la misma solicitud caen en la misma particion y conservan su orden.
 */
@Component
public class SolicitudEventosProducer {

    private static final Logger log = LoggerFactory.getLogger(SolicitudEventosProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    // Jackson 3: java.time.Instant se escribe como texto ISO-8601 UTC (ej: 2026-12-01T05:10:00Z)
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final String topicoCreadas;
    private final String topicoEstados;

    public SolicitudEventosProducer(KafkaTemplate<String, String> kafkaTemplate,
                                    @Value("${app.kafka.topico.creadas}") String topicoCreadas,
                                    @Value("${app.kafka.topico.estados}") String topicoEstados) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicoCreadas = topicoCreadas;
        this.topicoEstados = topicoEstados;
    }

    public void publicarCreada(Solicitud solicitud) {
        SolicitudCreadaEvento evento = new SolicitudCreadaEvento(
                UUID.randomUUID().toString(),
                solicitud.getId(),
                solicitud.getPrioridad(),
                solicitud.getCategoriaId(),
                Instant.now());
        enviar(topicoCreadas, String.valueOf(solicitud.getId()), evento.eventId(), evento);
    }

    public void publicarCambioEstado(Long solicitudId, Estado anterior, Estado nuevo) {
        SolicitudEstadoEvento evento = new SolicitudEstadoEvento(
                UUID.randomUUID().toString(),
                solicitudId,
                anterior.name(),
                nuevo.name(),
                Instant.now());
        enviar(topicoEstados, String.valueOf(solicitudId), evento.eventId(), evento);
    }

    private void enviar(String topico, String key, String eventId, Object evento) {
        Map<String, String> ctx = new HashMap<>();
        ctx.put("rol", "productor");
        ctx.put("topico", topico);
        ctx.put("key", key);
        ctx.put("eventId", eventId);
        try {
            String json = jsonMapper.writeValueAsString(evento);
            kafkaTemplate.send(topico, key, json).whenComplete((resultado, error) -> {
                Map<String, String> fin = new HashMap<>(ctx);
                if (error == null) {
                    fin.put("particion", String.valueOf(resultado.getRecordMetadata().partition()));
                    fin.put("offset", String.valueOf(resultado.getRecordMetadata().offset()));
                    fin.put("resultado", "ENVIO_CONFIRMADO");
                    LogOperacion.conContexto(fin, () -> log.info("Evento {} confirmado por Kafka en {}", eventId, topico));
                } else {
                    fin.put("resultado", "ENVIO_FALLIDO");
                    fin.put("motivo", error.getClass().getSimpleName() + ": " + error.getMessage());
                    LogOperacion.conContexto(fin, () -> log.error("No se pudo publicar el evento {} en {}", eventId, topico));
                }
            });
        } catch (RuntimeException e) {
            // La operacion de negocio ya quedo guardada en RDS; el fallo del envio queda registrado para reprocesar
            Map<String, String> fin = new HashMap<>(ctx);
            fin.put("resultado", "ENVIO_FALLIDO");
            fin.put("motivo", e.getClass().getSimpleName() + ": " + e.getMessage());
            LogOperacion.conContexto(fin, () -> log.error("No se pudo publicar el evento {} en {}", eventId, topico));
        }
    }
}
