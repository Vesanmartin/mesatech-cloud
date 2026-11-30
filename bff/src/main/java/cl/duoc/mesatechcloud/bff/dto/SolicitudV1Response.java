package cl.duoc.mesatechcloud.bff.dto;

import java.time.LocalDateTime;

public class SolicitudV1Response {

    private Long id;
    private String titulo;
    private String descripcion;
    private Long categoriaId;
    private String categoria;
    private String prioridad;
    private String usuarioId;
    private String estado;
    private LocalDateTime fechaCreacion;

    public static SolicitudV1Response desde(SolicitudDTO dto) {
        SolicitudV1Response v1 = new SolicitudV1Response();
        v1.id = dto.getId();
        v1.titulo = dto.getTitulo();
        v1.descripcion = dto.getDescripcion();
        v1.categoriaId = dto.getCategoriaId();
        v1.categoria = dto.getCategoria();
        v1.prioridad = dto.getPrioridad();
        v1.usuarioId = dto.getUsuarioId();
        v1.estado = dto.getEstado();
        v1.fechaCreacion = dto.getFechaCreacion();
        return v1;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public Long getCategoriaId() { return categoriaId; }
    public String getCategoria() { return categoria; }
    public String getPrioridad() { return prioridad; }
    public String getUsuarioId() { return usuarioId; }
    public String getEstado() { return estado; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}