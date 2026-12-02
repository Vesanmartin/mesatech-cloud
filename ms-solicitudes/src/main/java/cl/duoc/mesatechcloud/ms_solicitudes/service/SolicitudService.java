package cl.duoc.mesatechcloud.ms_solicitudes.service;

import cl.duoc.mesatechcloud.ms_solicitudes.exception.CategoriaNoDisponibleException;
import cl.duoc.mesatechcloud.ms_solicitudes.kafka.producer.SolicitudEventosProducer;
import cl.duoc.mesatechcloud.ms_solicitudes.model.CategoriaLocal;
import cl.duoc.mesatechcloud.ms_solicitudes.model.Estado;
import cl.duoc.mesatechcloud.ms_solicitudes.model.Solicitud;
import cl.duoc.mesatechcloud.ms_solicitudes.repository.CategoriaLocalRepository;
import cl.duoc.mesatechcloud.ms_solicitudes.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import cl.duoc.mesatechcloud.ms_solicitudes.exception.SolicitudNoEncontradaException;
import cl.duoc.mesatechcloud.ms_solicitudes.exception.TransicionEstadoInvalidaException;
import java.util.List;
import java.util.Set;

@Service  // Acordarse que marca logica del negocio
public class SolicitudService {

    private final SolicitudRepository solicitudRepository;     //inywccion de dependencia por constructor, compara al @aUTOWired
    private final CategoriaLocalRepository categoriaLocalRepository;
    private final SolicitudEventosProducer eventosProducer; // EP3: publica los hechos de negocio en Kafka

    public SolicitudService(SolicitudRepository solicitudRepository, CategoriaLocalRepository categoriaLocalRepository,
                            SolicitudEventosProducer eventosProducer){
        this.solicitudRepository =solicitudRepository;
        this.categoriaLocalRepository = categoriaLocalRepository;
        this.eventosProducer = eventosProducer;
    }

    private static final Set<String> CANALES_VALIDOS = Set.of(
            "WEB", "CALL_CENTER", "WHATSAPP", "CORREO", "PRESENCIAL"
    );

    /**
     * EP2: la categoria debe existir en la COPIA LOCAL (recibida por RabbitMQ).
     * Nunca se consulta la base de Catalogo.
     */
    public Solicitud crear (Solicitud solicitud){
        if (solicitud.getCategoriaId() == null) {
            throw new CategoriaNoDisponibleException("Debe indicar categoriaId, elegido desde las categorias disponibles");
        }
        CategoriaLocal categoria = categoriaLocalRepository.findByCategoriaId(solicitud.getCategoriaId())
                .orElseThrow(() -> new CategoriaNoDisponibleException(
                        "La categoria " + solicitud.getCategoriaId() + " aun no esta disponible en Solicitudes. "
                        + "Si se acaba de crear, espere unos segundos e intente nuevamente."));

        solicitud.setId(null);
        solicitud.setCategoria(categoria.getNombre()); // nombre tomado de la copia local, no del cliente
        solicitud.setPrioridad(normalizarPrioridad(solicitud.getPrioridad()));
        solicitud.setSlaEstimadoHoras(calcularSlaHoras(solicitud.getPrioridad()));
        solicitud.setCanalAtencion(normalizarCanal(solicitud.getCanalAtencion()));


        Solicitud guardada = solicitudRepository.save(solicitud);
        // EP3: el evento nace de la operacion real, despues de guardar en RDS
        eventosProducer.publicarCreada(guardada);
        return guardada;

    }

    public List <Solicitud> listarTodas(){
        return solicitudRepository.findAll();
    }

    public List<Solicitud> listarPorUsuario(String usuarioId){
        return solicitudRepository.findByUsuarioId(usuarioId);
    }

    public Solicitud cambiarEstado(Long id, Estado nuevoEstado){
    // Si el id no existe se lanza SolicitudNoEncontradaException -> ManejadorErrores responde 404 (antes era 500)
    Solicitud solicitud = solicitudRepository.findById(id)
            .orElseThrow(() -> new SolicitudNoEncontradaException("Solicitud no encontrada con id " + id));

    if (nuevoEstado == Estado.RESUELTA && solicitud.getEstado() != Estado.EN_PROCESO) {
        throw new TransicionEstadoInvalidaException(
            "No se puede marcar como RESUELTA una solicitud que no está EN_PROCESO (estado actual: " + solicitud.getEstado() + ")"
        );
    }

    Estado estadoAnterior = solicitud.getEstado();
    solicitud.setEstado(nuevoEstado);
    Solicitud guardada = solicitudRepository.save(solicitud);
    // EP3: solo se publica si el estado realmente cambio
    if (estadoAnterior != nuevoEstado) {
        eventosProducer.publicarCambioEstado(guardada.getId(), estadoAnterior, nuevoEstado);
    }
    return guardada;
    }

        private String normalizarPrioridad(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) {
            return "MEDIA";
        }
        String p = prioridad.trim().toUpperCase();
        return switch (p) {
            case "URGENTE", "ALTA", "MEDIA", "BAJA" -> p;
            default -> p;
        };
    }

    private int calcularSlaHoras(String prioridad) {
        return switch (prioridad) {
            case "URGENTE" -> 2;
            case "ALTA" -> 4;
            case "MEDIA" -> 24;
            case "BAJA" -> 48;
            default -> 24;
        };
    }

    private String normalizarCanal(String canal) {
        if (canal == null || canal.isBlank()) {
            return "WEB";
        }
        String c = canal.trim().toUpperCase();
        return CANALES_VALIDOS.contains(c) ? c : "WEB";
    }


}