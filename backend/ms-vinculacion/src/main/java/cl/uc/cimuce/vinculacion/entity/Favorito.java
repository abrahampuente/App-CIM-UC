package cl.uc.cimuce.vinculacion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Proyecto marcado como favorito por un dispositivo (sin login). */
@Entity
@Table(name = "favorito", uniqueConstraints = @UniqueConstraint(name = "uk_favorito_dispositivo_proyecto",
        columnNames = {"dispositivo_id", "id_proyecto"}))
public class Favorito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_favorito")
    private Long idFavorito;

    @Column(name = "dispositivo_id", nullable = false, length = 36)
    private String dispositivoId;

    @Column(name = "id_proyecto", nullable = false)
    private Long idProyecto;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    public Favorito() {
    }

    public Favorito(String dispositivoId, Long idProyecto) {
        this.dispositivoId = dispositivoId;
        this.idProyecto = idProyecto;
    }

    @PrePersist
    void alCrear() {
        fechaCreacion = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    public Long getIdFavorito() {
        return idFavorito;
    }

    public void setIdFavorito(Long idFavorito) {
        this.idFavorito = idFavorito;
    }

    public String getDispositivoId() {
        return dispositivoId;
    }

    public Long getIdProyecto() {
        return idProyecto;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Instant fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
