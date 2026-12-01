package com.vanguard.wsvanguard.entity;

import java.io.Serializable;
import java.math.BigDecimal;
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
@Table(name = "archivos_vanguard_items")
public class ArchivosEdiItems implements Serializable {

    private static final long serialVersionUID = -8464055367583380531L;

    @Id
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "id_vanguard_detalle", nullable = true)
    private Integer idDetalle;

    @Column(name = "fecha_cr", nullable = true)
    private Date fechaCr;

    @Column(name = "item_unique_id", nullable = true)
    private String itemId;

    @Column(name = "item_number", nullable = true)
    private Integer itemNumber;

    @Column(name = "pieces", nullable = true)
    private Integer pieces;

    @Column(name = "wgt_imperial", nullable = true)
    private BigDecimal wgtImperial;

    @Column(name = "wgt_metric", nullable = true)
    private BigDecimal wgtMetric;

    @Column(name = "vol_imperial", nullable = true)
    private BigDecimal volImperial;

    @Column(name = "vol_metric", nullable = true)
    private BigDecimal volMetric;

    @Column(name = "marks", nullable = true)
    private String marks;

    @Column(name = "description", nullable = true)
    private String description;

    @Column(name = "cfs_comments", nullable = true)
    private String cfsComments;
}
