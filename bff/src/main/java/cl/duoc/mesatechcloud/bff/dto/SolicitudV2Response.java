package cl.duoc.mesatechcloud.bff.dto;

import java.time.LocalDateTime;

public class SolicitudV2Response {

    private Long id;
    private String titulo;
    private String descripcion;
    private Long categoriaId;
    private String categoria;
    private String prioridad;
    private Solicitante solicitante;
    private Integer slaEstimadoHoras;
    private String canalAtencion;
    private String estado;
    private LocalDateTime fechaCreacion;

    public static SolicitudV2Response desde(SolicitudDTO dto) {
        SolicitudV2Response v2 = new SolicitudV2Response();
        v2.id = dto.getId();
        v2.titulo = dto.getTitulo();
        v2.descripcion = dto.getDescripcion();
        v2.categoriaId = dto.getCategoriaId();
        v2.categoria = dto.getCategoria();
        v2.prioridad = dto.getPrioridad();
        v2.solicitante = new Solicitante(dto.getUsuarioId());
        v2.slaEstimadoHoras = dto.getSlaEstimadoHoras();
        v2.canalAtencion = dto.getCanalAtencion();
        v2.estado = dto.getEstado();
        v2.fechaCreacion = dto.getFechaCreacion();
        return v2;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public Long getCategoriaId() { return categoriaId; }
    public String getCategoria() { return categoria; }
    public String getPrioridad() { return prioridad; }
    public Solicitante getSolicitante() { return solicitante; }
    public Integer getSlaEstimadoHoras() { return slaEstimadoHoras; }
    public String getCanalAtencion() { return canalAtencion; }
    public String getEstado() { return estado; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }

    public static class Solicitante {
        private String email;

        public Solicitante(String email) {
            this.email = email;
        }

        public String getEmail() { return email; }
    }
}