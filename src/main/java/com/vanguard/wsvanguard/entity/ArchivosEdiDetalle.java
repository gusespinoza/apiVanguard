package com.vanguard.wsvanguard.entity;

import java.io.Serializable;
import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "archivos_vanguard_detalle")
public class ArchivosEdiDetalle implements Serializable {

    private static final long serialVersionUID = -8464055367583380531L;

    @Id
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "id_archivo_vanguard", nullable = true)
    private Integer idArchivo;

    @Column(name = "bl", nullable = true)
    private String bl;

    @Column(name = "contenedor", nullable = true)
    private String contenedor;

    @Column(name = "estado_contenedor", nullable = true)
    private Date estadoContenedor;

    @Column(name = "datos_descarga", nullable = true)
    private Date datosDescarga;

    @Column(name = "liberacionCarga", nullable = true)
    private Date liberacionCarga;

    @Column(name = "fecha_cr", nullable = true)
    private Date fechaCr;

    @Column(name = "fecha_up", nullable = true)
    private Date fechaUp;
}
