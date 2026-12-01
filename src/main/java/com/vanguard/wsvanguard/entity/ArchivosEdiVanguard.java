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
@Table(name = "archivos_vanguard")
public class ArchivosEdiVanguard implements Serializable {

    private static final long serialVersionUID = -8464055367583380531L;

    @Id
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "nombre_archivo", nullable = true)
    private String nombreArchivo;

    @Column(name = "mensaje", nullable = true)
    private String mensaje;

    @Column(name = "fecha_cr", nullable = true)
    private Date fechaCr;

    @Column(name = "tipo_archivo", nullable = true)
    private String tipoArchivo;

    @Column(name = "correo_contacto", nullable = true)
    private String correoContacto;

    @Column(name = "envelope_id", nullable = true)
    private String envelopeId;

    @Column(name = "fecha_transmision", nullable = true)
    private Date fechaTransmision;

    @Column(name = "nombre_contacto", nullable = true)
    private String nombreContacto;

    @Column(name = "vls_file_id", nullable = true)
    private String vlsFileId;

    @Column(name = "sender_id", nullable = true)
    private String senderId;
}
