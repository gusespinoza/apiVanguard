package com.eculine.wsecu.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "vista_ecu")
public class VistaEcu implements Serializable {

    private static final long serialVersionUID = -8464055367583380531L;

    @Id
    @Column(name = "bl", nullable = true)
    private String bl;

    @Column(name = "movimiento", nullable = true)
    private String movimiento;

    @Column(name = "consignatario", nullable = true)
    private String consignatario;

    //@Column(name = "forwarder", nullable = true)
    //private String forwarder;

    @Column(name = "cantidad", nullable = true)
    private Integer cantidad;

    @Column(name = "bulto", nullable = true)
    private String tipoBulto;

    @Column(name = "peso", nullable = true)
    private BigDecimal peso;

    @Column(name = "volumen", nullable = true)
    private BigDecimal volumen;

    @Column(name = "estado", nullable = true)
    private String estado;

    //@Column(name = "estado_ecu", nullable = true)
    //private Integer estadoEcu;

    //@Column(name = "fecha_descon", nullable = true)
    //private Date fechaDesconsolidado;

    //@Column(name = "estado_10", nullable = true)
    //private Date fechaEstado10;

    //@Column(name = "estado_20", nullable = true)
    //private Date fechaEstado20;

    //@Column(name = "estado_50", nullable = true)
    //private Date fechaEstado50;

    @Column(name = "etiqueta", nullable = true)
    private String etiqueta;

    //@Column(name = "papeleta", nullable = true)
    //private String papeleta;

    //@Column(name = "tarjado", nullable = true)
    //private Integer tarjado;

    //@Column(name = "estado_carga", nullable = true)
    //private String estadoCarga;

    //@Column(name = "marcas", nullable = true)
    //private String marcas;

    //@Column(name = "id_carga", nullable = true)
    //private Integer idCarga;

}
