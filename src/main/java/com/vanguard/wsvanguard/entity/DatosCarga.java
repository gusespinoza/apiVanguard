package com.vanguard.wsvanguard.entity;

import java.io.Serializable;
import java.util.Date;

import javax.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "temporal")
@NamedNativeQuery(
    name = "DatosCarga.getDatosCargas",
    query = "EXEC VANGUARD_DATOS_CARGAS :bl",
    resultSetMapping = "DatosCargasMapping"
)
@SqlResultSetMapping(
    name = "DatosCargasMapping",
    classes = @ConstructorResult(
        targetClass = DatosCarga.class,
        columns = {
            @ColumnResult(name = "bl", type = String.class),
            @ColumnResult(name = "envelopeId", type = String.class),
            @ColumnResult(name = "containerNo", type = String.class),
            @ColumnResult(name = "vlsFileNo", type = String.class),
            @ColumnResult(name = "pieces", type = Integer.class),
            @ColumnResult(name = "contactName", type = String.class),
            @ColumnResult(name = "contactEmail", type = String.class),
            @ColumnResult(name = "itemUniqueId", type = String.class),
            @ColumnResult(name = "senderId", type = String.class),
            @ColumnResult(name = "weight", type = String.class),
            @ColumnResult(name = "volume", type = String.class),
            @ColumnResult(name = "marks", type = String.class),
            @ColumnResult(name = "description", type = String.class),
            @ColumnResult(name = "cfsComments", type = String.class),
            @ColumnResult(name = "fechaEstado", type = Date.class)

        }
    )
)
public class DatosCarga implements Serializable {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bl")
    private String bl;

    @Column(name = "envelopeId")
    private String envelopeId;
    
    @Column(name = "containerNo")
    private String containerNo;
    
    @Column(name = "vlsFileNo")
    private String vlsFileNo;

    @Column(name = "pieces")
    private Integer pieces;

    @Column(name = "contactName")
    private String contactName;
    
    @Column(name = "contactEmail")
    private String contactEmail;

    @Column(name = "itemUniqueId")
    private String itemUniqueId;

    @Column(name = "senderId")
    private String senderId;
    
    @Column(name = "weight")
    private String weight;

    @Column(name = "volume")
    private String volume;

    @Column(name = "marks")
    private String marks;

    @Column(name = "description")
    private String description;

    @Column(name = "cfsComments")
    private String cfsComments;
    
    @Column(name = "fechaEstado")
    private Date fechaEstado;
}