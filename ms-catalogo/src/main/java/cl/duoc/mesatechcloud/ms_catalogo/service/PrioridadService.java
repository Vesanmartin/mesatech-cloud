package cl.duoc.mesatechcloud.ms_catalogo.service;

import cl.duoc.mesatechcloud.ms_catalogo.kafka.producer.PrioridadEventosProducer;
import cl.duoc.mesatechcloud.ms_catalogo.model.Prioridad;
import cl.duoc.mesatechcloud.ms_catalogo.repository.PrioridadRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PrioridadService {

    private final PrioridadRepository prioridadRepository;
    private final PrioridadEventosProducer eventosProducer; // EP3: publica el cambio de nombre en Kafka

    public PrioridadService(PrioridadRepository prioridadRepository, PrioridadEventosProducer eventosProducer) {
        this.prioridadRepository = prioridadRepository;
        this.eventosProducer = eventosProducer;
    }

    public List<Prioridad> listar() {
        return prioridadRepository.findAll();
    }

    public Prioridad crear(Prioridad prioridad) {
        return prioridadRepository.save(prioridad);
    }

    public Prioridad actualizar(Long id, Prioridad prioridad) {
        // Se lee el nombre anterior ANTES de guardar para poder compararlo
        String nombreAnterior = prioridadRepository.findById(id).map(Prioridad::getNombre).orElse(null);
        prioridad.setId(id);
        Prioridad guardada = prioridadRepository.save(prioridad);
        // EP3: solo hay evento si existia la prioridad y el nombre cambio (aunque sea solo en mayusculas o espacios)
        if (nombreAnterior != null && !nombreAnterior.equals(guardada.getNombre())) {
            eventosProducer.publicarRenombrada(id, nombreAnterior, guardada.getNombre());
        }
        return guardada;
    }

    public void eliminar(Long id) {
        prioridadRepository.deleteById(id);
    }
}