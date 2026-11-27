package cl.uc.cimuce.catalogo.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/** Ítem del catálogo: proyecto, capacidad I+D o publicación. */
@Entity
@Table(name = "proyecto")
public class Proyecto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_proyecto")
    private Long idProyecto;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(name = "descripcion_breve", nullable = false, length = 300)
    private String descripcionBreve;

    @Column(name = "descripcion_detallada", nullable = false, length = 2000)
    private String descripcionDetallada;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contenido", nullable = false, length = 20)
    private TipoContenido tipoContenido;

    @Column(name = "area_tematica", nullable = false, length = 60)
    private String areaTematica;

    @Column(name = "ano_ejecucion", nullable = false)
    private Integer anoEjecucion;

    @Column(name = "estado_proyecto", nullable = false, length = 30)
    private String estadoProyecto;

    @Column(name = "imagen_key", nullable = false, length = 60)
    private String imagenKey;

    /** Código impreso en el QR de la feria (solo ítems de tipo PROYECTO). */
    @Column(name = "codigo_qr", unique = true, length = 20)
    private String codigoQr;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "proyecto_perfil", joinColumns = @JoinColumn(name = "id_proyecto"))
    @OrderColumn(name = "orden")
    @Enumerated(EnumType.STRING)
    @Column(name = "perfil", nullable = false, length = 20)
    private List<PerfilUsuario> perfilesAfines = new ArrayList<>();

    public Long getIdProyecto() {
        return idProyecto;
    }

    public void setIdProyecto(Long idProyecto) {
        this.idProyecto = idProyecto;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcionBreve() {
        return descripcionBreve;
    }

    public void setDescripcionBreve(String descripcionBreve) {
        this.descripcionBreve = descripcionBreve;
    }

    public String getDescripcionDetallada() {
        return descripcionDetallada;
    }

    public void setDescripcionDetallada(String descripcionDetallada) {
        this.descripcionDetallada = descripcionDetallada;
    }

    public TipoContenido getTipoContenido() {
        return tipoContenido;
    }

    public void setTipoContenido(TipoContenido tipoContenido) {
        this.tipoContenido = tipoContenido;
    }

    public String getAreaTematica() {
        return areaTematica;
    }

    public void setAreaTematica(String areaTematica) {
        this.areaTematica = areaTematica;
    }

    public Integer getAnoEjecucion() {
        return anoEjecucion;
    }

    public void setAnoEjecucion(Integer anoEjecucion) {
        this.anoEjecucion = anoEjecucion;
    }

    public String getEstadoProyecto() {
        return estadoProyecto;
    }

    public void setEstadoProyecto(String estadoProyecto) {
        this.estadoProyecto = estadoProyecto;
    }

    public String getImagenKey() {
        return imagenKey;
    }

    public void setImagenKey(String imagenKey) {
        this.imagenKey = imagenKey;
    }

    public String getCodigoQr() {
        return codigoQr;
    }

    public void setCodigoQr(String codigoQr) {
        this.codigoQr = codigoQr;
    }

    public List<PerfilUsuario> getPerfilesAfines() {
        return perfilesAfines;
    }

    public void setPerfilesAfines(List<PerfilUsuario> perfilesAfines) {
        this.perfilesAfines = perfilesAfines;
    }
}
