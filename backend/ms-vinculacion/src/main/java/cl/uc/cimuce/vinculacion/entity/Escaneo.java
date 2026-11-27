package cl.uc.cimuce.vinculacion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Registro de un QR escaneado en el Modo Feria. */
@Entity
@Table(name = "escaneo", indexes = @Index(name = "ix_escaneo_dispositivo", columnList = "dispositivo_id"))
public class Escaneo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_escaneo")
    private Long idEscaneo;

    @Column(name = "dispositivo_id", nullable = false, length = 36)
    private String dispositivoId;

    @Column(name = "codigo_qr", nullable = false, length = 20)
    private String codigoQr;

    @Column(name = "id_proyecto", nullable = false)
    private Long idProyecto;

    /** Título del proyecto al momento del escaneo (copia, para listar el historial sin consultar el catálogo). */
    @Column(name = "titulo_proyecto", nullable = false, length = 150)
    private String tituloProyecto;

    @Column(name = "fecha_escaneo", nullable = false, updatable = false)
    private Instant fechaEscaneo;

    @PrePersist
    void alCrear() {
        fechaEscaneo = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    public Long getIdEscaneo() {
        return idEscaneo;
    }

    public void setIdEscaneo(Long idEscaneo) {
        this.idEscaneo = idEscaneo;
    }

    public String getDispositivoId() {
        return dispositivoId;
    }

    public void setDispositivoId(String dispositivoId) {
        this.dispositivoId = dispositivoId;
    }

    public String getCodigoQr() {
        return codigoQr;
    }

    public void setCodigoQr(String codigoQr) {
        this.codigoQr = codigoQr;
    }

    public Long getIdProyecto() {
        return idProyecto;
    }

    public void setIdProyecto(Long idProyecto) {
        this.idProyecto = idProyecto;
    }

    public String getTituloProyecto() {
        return tituloProyecto;
    }

    public void setTituloProyecto(String tituloProyecto) {
        this.tituloProyecto = tituloProyecto;
    }

    public Instant getFechaEscaneo() {
        return fechaEscaneo;
    }

    public void setFechaEscaneo(Instant fechaEscaneo) {
        this.fechaEscaneo = fechaEscaneo;
    }
}
