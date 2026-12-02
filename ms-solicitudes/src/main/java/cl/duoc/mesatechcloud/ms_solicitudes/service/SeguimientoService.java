package cl.duoc.mesatechcloud.ms_solicitudes.service;

import cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento.SolicitudCreadaEvento;
import cl.duoc.mesatechcloud.ms_solicitudes.kafka.evento.SolicitudEstadoEvento;
import cl.duoc.mesatechcloud.ms_solicitudes.model.HistorialEstado;
import cl.duoc.mesatechcloud.ms_solicitudes.model.SeguimientoAtencion;
import cl.duoc.mesatechcloud.ms_solicitudes.repository.HistorialEstadoRepository;
import cl.duoc.mesatechcloud.ms_solicitudes.repository.SeguimientoAtencionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

/**
 * Reglas de negocio de los eventos de Solicitudes. Escribe SOLO en la RDS de Solicitudes.
 */
@Service
public class SeguimientoService {

    // Regla 1: prioridad alta (y la superior, URGENTE) -> atencion preferente; el resto -> normal
    public static final Set<String> PRIORIDADES_PREFERENTES = Set.of("ALTA", "URGENTE");

    // Regla 2: pasar a resuelta o cerrada -> sale de atencion; otro cambio valido -> sigue en seguimiento
    public static final Set<String> ESTADOS_FINALES = Set.of("RESUELTA", "CERRADA");

    private final SeguimientoAtencionRepository seguimientoRepository;
    private final HistorialEstadoRepository historialRepository;

    public SeguimientoService(SeguimientoAtencionRepository seguimientoRepository,
                              HistorialEstadoRepository historialRepository) {
        this.seguimientoRepository = seguimientoRepository;
        this.historialRepository = historialRepository;
    }

    public String decidirTipoAtencion(String prioridad) {
        return PRIORIDADES_PREFERENTES.contains(prioridad) ? "PREFERENTE" : "NORMAL";
    }

    public String decidirSeguimiento(String estadoNuevo) {
        return ESTADOS_FINALES.contains(estadoNuevo) ? "SALIO_DE_ATENCION" : "EN_SEGUIMIENTO";
    }

    /** Devuelve vacio si el eventId ya estaba guardado (reentrega de Kafka: no se duplica la fila). */
    public Optional<SeguimientoAtencion> registrarAtencion(SolicitudCreadaEvento e, String topico, int particion, long offset) {
        if (seguimientoRepository.existsByEventId(e.eventId())) {
            return Optional.empty();
        }
        SeguimientoAtencion s = new SeguimientoAtencion();
        s.setEventId(e.eventId());
        s.setSolicitudId(e.solicitudId());
        s.setPrioridad(e.prioridad());
        s.setTipoAtencion(decidirTipoAtencion(e.prioridad()));
        s.setFechaEventoUtc(e.ocurridoEn().toString());
        s.setFechaProcesamientoUtc(LocalDateTime.now(ZoneOffset.UTC));
        s.setTopico(topico);
        s.setParticion(particion);
        s.setKafkaOffset(offset);
        return Optional.of(seguimientoRepository.save(s));
    }

    public Optional<HistorialEstado> registrarCambioEstado(SolicitudEstadoEvento e, String topico, int particion, long offset) {
        if (historialRepository.existsByEventId(e.eventId())) {
            return Optional.empty();
        }
        HistorialEstado h = new HistorialEstado();
        h.setEventId(e.eventId());
        h.setSolicitudId(e.solicitudId());
        h.setEstadoAnterior(e.estadoAnterior());
        h.setEstadoNuevo(e.estadoNuevo());
        h.setEstadoSeguimiento(decidirSeguimiento(e.estadoNuevo()));
        h.setFechaEventoUtc(e.ocurridoEn().toString());
        h.setFechaProcesamientoUtc(LocalDateTime.now(ZoneOffset.UTC));
        h.setTopico(topico);
        h.setParticion(particion);
        h.setKafkaOffset(offset);
        return Optional.of(historialRepository.save(h));
    }
}
