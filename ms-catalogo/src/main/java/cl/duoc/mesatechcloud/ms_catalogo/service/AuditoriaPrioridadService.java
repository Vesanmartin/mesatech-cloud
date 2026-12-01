package cl.duoc.mesatechcloud.ms_catalogo.service;

import cl.duoc.mesatechcloud.ms_catalogo.kafka.evento.PrioridadRenombradaEvento;
import cl.duoc.mesatechcloud.ms_catalogo.model.AuditoriaCambioPrioridad;
import cl.duoc.mesatechcloud.ms_catalogo.repository.AuditoriaCambioPrioridadRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;

/**
 * Regla 3: si los nombres solo difieren en mayusculas o espacios -> CORRECCION_FORMATO;
 * cualquier otro cambio -> REQUIERE_REVISION del responsable del catalogo. Escribe SOLO en la RDS de Catalogo.
 */
@Service
public class AuditoriaPrioridadService {

    private final AuditoriaCambioPrioridadRepository auditoriaRepository;

    public AuditoriaPrioridadService(AuditoriaCambioPrioridadRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    /** Quita todos los espacios y pasa a minusculas: "Alta  " y "ALTA" quedan iguales; "ALTA" y "CRITICA" no. */
    static String normalizar(String nombre) {
        return nombre.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    public String decidirRevision(String nombreAnterior, String nombreNuevo) {
        return normalizar(nombreAnterior).equals(normalizar(nombreNuevo))
                ? "CORRECCION_FORMATO"
                : "REQUIERE_REVISION";
    }

    public Optional<AuditoriaCambioPrioridad> registrar(PrioridadRenombradaEvento e, String topico, int particion, long offset) {
        if (auditoriaRepository.existsByEventId(e.eventId())) {
            return Optional.empty();
        }
        AuditoriaCambioPrioridad a = new AuditoriaCambioPrioridad();
        a.setEventId(e.eventId());
        a.setPrioridadId(e.prioridadId());
        a.setNombreAnterior(e.nombreAnterior());
        a.setNombreNuevo(e.nombreNuevo());
        a.setResultadoRevision(decidirRevision(e.nombreAnterior(), e.nombreNuevo()));
        a.setFechaEventoUtc(e.ocurridoEn().toString());
        a.setFechaProcesamientoUtc(LocalDateTime.now(ZoneOffset.UTC));
        a.setTopico(topico);
        a.setParticion(particion);
        a.setKafkaOffset(offset);
        return Optional.of(auditoriaRepository.save(a));
    }
}
