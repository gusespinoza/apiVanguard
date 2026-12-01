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
@NamedNativeQuery(name = "ContenedoresIngresados.getContenedoresIngresados", query = "EXEC VANGUARD_CONTENEDORES_INGRESADOS :contenedor", resultSetMapping = "ContenedoresIngresadosMapping")
@SqlResultSetMapping(name = "ContenedoresIngresadosMapping", classes = @ConstructorResult(targetClass = ContenedoresIngresados.class, columns = {
        @ColumnResult(name = "containerNo", type = String.class),
        @ColumnResult(name = "vlsFileNo", type = String.class),
        @ColumnResult(name = "contactName", type = String.class),
        @ColumnResult(name = "contactEmail", type = String.class),
        @ColumnResult(name = "envelopeId", type = String.class),
        @ColumnResult(name = "fechaIngreso", type = Date.class),
        @ColumnResult(name = "senderId", type = String.class)
}))
public class ContenedoresIngresados implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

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

    @Column(name = "fechaIngreso")
    private Date fechaIngreso;

    @Column(name = "senderId")
    private String senderId;

    // Agrega este constructor explícito debajo de tus campos
    public ContenedoresIngresados(String containerNo, String vlsFileNo, String contactName,
            String contactEmail, String envelopeId, Date fechaIngreso,
            String senderId) {
        this.containerNo = containerNo;
        this.vlsFileNo = vlsFileNo;
        this.contactName = contactName;
        this.contactEmail = contactEmail;
        this.envelopeId = envelopeId;
        this.fechaIngreso = fechaIngreso;
        this.senderId = senderId;
    }
}