package cl.duoc.mesatechcloud.bff.dto;

import java.time.LocalDateTime;

public class SolicitudDTO {

    private Long id;
    private String titulo;
    private String descripcion;
    private String categoria;
    private String prioridad;
    private String usuarioId;
    private String estado;
    private LocalDateTime fechaCreacion;
    private Long categoriaId;
    private Integer slaEstimadoHoras;
    private String canalAtencion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getPrioridad() { return prioridad; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }

    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }


    

    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }

    public Integer getSlaEstimadoHoras() { return slaEstimadoHoras; }
    public void setSlaEstimadoHoras(Integer slaEstimadoHoras) { this.slaEstimadoHoras = slaEstimadoHoras; }

    public String getCanalAtencion() { return canalAtencion; }
    public void setCanalAtencion(String canalAtencion) { this.canalAtencion = canalAtencion; }
}