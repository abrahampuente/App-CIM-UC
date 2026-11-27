package cl.uc.cimuce.catalogo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Tabla relacional explícita Proyecto - Integrante (modelo de datos original). */
@Entity
@Table(name = "proyecto_integrante",
        uniqueConstraints = @UniqueConstraint(name = "uk_proyecto_integrante",
                columnNames = {"id_proyecto", "id_integrante"}))
public class ProyectoIntegrante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_relacion")
    private Long idRelacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_proyecto", nullable = false)
    private Proyecto proyecto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_integrante", nullable = false)
    private Integrante integrante;

    protected ProyectoIntegrante() {
    }

    public ProyectoIntegrante(Proyecto proyecto, Integrante integrante) {
        this.proyecto = proyecto;
        this.integrante = integrante;
    }

    public Long getIdRelacion() {
        return idRelacion;
    }

    public Proyecto getProyecto() {
        return proyecto;
    }

    public Integrante getIntegrante() {
        return integrante;
    }
}
