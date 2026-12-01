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
    name = "CargaLiberada.getCargasLiberadas",
    query = "EXEC VANGUARD_CARGAS_LIBERADAS",
    resultSetMapping = "CargasLiberadasMapping"
)
@SqlResultSetMapping(
    name = "CargasLiberadasMapping",
    classes = @ConstructorResult(
        targetClass = CargaLiberada.class,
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
            @ColumnResult(name = "patente", type = String.class),
            @ColumnResult(name = "marks", type = String.class),
            @ColumnResult(name = "fechaSalida", type = Date.class)
        }
    )
)
public class CargaLiberada implements Serializable {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bl")
    private String bl;
    
    @Column(name = "containerNo")
    private String containerNo;
    
    @Column(name = "vlsFileNo")
    private String vlsFileNo;
    
    @Column(name = "contactName")
    private String contactName;
    
    @Column(name = "contactEmail")
    private String contactEmail;
    
    @Column(name = "envelopeId")
    private String envelopeId;
    
    @Column(name = "fecha_salida")
    private Date fechaSalida;

    @Column(name = "patente")
    private String patente;

    @Column(name = "itemUniqueId")
    private String itemUniqueId;

    @Column(name = "pieces")
    private String pieces;

    @Column(name = "marks")
    private String marks;

    @Column(name = "senderId")
    private String senderId;

}