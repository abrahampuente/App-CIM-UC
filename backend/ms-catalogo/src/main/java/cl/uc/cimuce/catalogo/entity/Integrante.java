package cl.uc.cimuce.catalogo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Persona del equipo (datos sintéticos, NF3). */
@Entity
@Table(name = "integrante")
public class Integrante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_integrante")
    private Long idIntegrante;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(name = "nombre_corto", nullable = false, length = 60)
    private String nombreCorto;

    @Column(name = "rol_cargo", nullable = false, length = 80)
    private String rolCargo;

    @Column(name = "organizacion_asociada", nullable = false, length = 120)
    private String organizacionAsociada;

    public Long getIdIntegrante() {
        return idIntegrante;
    }

    public void setIdIntegrante(Long idIntegrante) {
        this.idIntegrante = idIntegrante;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getNombreCorto() {
        return nombreCorto;
    }

    public void setNombreCorto(String nombreCorto) {
        this.nombreCorto = nombreCorto;
    }

    public String getRolCargo() {
        return rolCargo;
    }

    public void setRolCargo(String rolCargo) {
        this.rolCargo = rolCargo;
    }

    public String getOrganizacionAsociada() {
        return organizacionAsociada;
    }

    public void setOrganizacionAsociada(String organizacionAsociada) {
        this.organizacionAsociada = organizacionAsociada;
    }
}
