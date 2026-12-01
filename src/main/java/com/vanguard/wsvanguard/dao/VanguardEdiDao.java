package com.vanguard.wsvanguard.dao;

import java.util.Date;
import java.util.List;

import javax.transaction.Transactional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vanguard.wsvanguard.entity.ArchivosEdiVanguard;
import com.vanguard.wsvanguard.entity.ArchivosEdiDetalle;
import com.vanguard.wsvanguard.entity.ArchivosEdiItems;

@Repository
public interface VanguardEdiDao extends JpaRepository<ArchivosEdiVanguard, Integer> {

        @Transactional
        @Query(value = "INSERT INTO [dbo].[archivos_vanguard] " +
                        "([nombre_archivo], [mensaje], [fecha_cr], [tipo_archivo], [envelope_id], [fecha_transmision], [correo_contacto], [sender_id], [nombre_contacto], [vls_file_id]) "
                        +
                        "OUTPUT INSERTED.id " +
                        "VALUES (:#{#archivo.nombreArchivo}, :#{#archivo.mensaje}, " +
                        ":#{#archivo.fechaCr}, :#{#archivo.tipoArchivo}, :#{#archivo.envelopeId}," +
                        ":#{#archivo.fechaTransmision}, :#{#archivo.correoContacto}, :#{#archivo.senderId}, :#{#archivo.nombreContacto}, :#{#archivo.vlsFileId});", nativeQuery = true)
        Integer guardarArchivo(@Param("archivo") ArchivosEdiVanguard archivo);

        @Transactional
        @Query(value = "INSERT INTO [dbo].[archivos_vanguard_detalle] " +
                        "([id_archivo_vanguard], [bl], [contenedor], [fecha_cr]) " +
                        "OUTPUT INSERTED.id " +
                        "VALUES (:#{#detalle.idArchivo}, :#{#detalle.bl}, :#{#detalle.contenedor}, " +
                        ":#{#detalle.fechaCr});", nativeQuery = true)
        Integer guardarDetalle(@Param("detalle") ArchivosEdiDetalle detalle);

        @Modifying
        @Transactional
        @Query(value = "INSERT INTO [dbo].[archivos_vanguard_items] " +
                        "([id_vanguard_detalle], [fecha_cr], [item_unique_id], [item_number], " +
                        "[pieces], [wgt_imperial], [wgt_metric], [vol_imperial], [vol_metric], " +
                        "[marks], [description], [cfs_comments]) " +
                        "VALUES (:#{#item.idDetalle}, :#{#item.fechaCr}, :#{#item.itemId}, " +
                        ":#{#item.itemNumber}, :#{#item.pieces}, :#{#item.wgtImperial}, " +
                        ":#{#item.wgtMetric}, :#{#item.volImperial}, :#{#item.volMetric}, " +
                        ":#{#item.marks}, :#{#item.description}, :#{#item.cfsComments});", nativeQuery = true)
        void guardarItem(@Param("item") ArchivosEdiItems item);

        @Query(value = "EXEC VANGUARD_CONTENEDORES_INGRESADOS_TEST :contenedor, :estado ;", nativeQuery = true)
        List<Object[]> getContenedoresIngresadosRaw(@Param("contenedor") String contenedor, @Param("estado") String estado);

        @Query(value = "EXEC VANGUARD_CARGAS_LIBERADAS :bl", nativeQuery = true)
        List<Object[]> getCargasLiberadas(@Param("bl") String bl);

        @Query(value = "EXEC VANGUARD_DATOS_CARGAS_TEST :contenedor", nativeQuery = true)
        List<Object[]> getDatosCargasRaw(@Param("contenedor") String bl);

        @Modifying
        @Transactional
        @Query(value = "EXEC ACTUALIZAR_ESTADOCONTENEDOR_VANGUARD_TEST :contenedor, :estadoContenedor, :xml, :fecha ;", nativeQuery = true)
        void actualizarEstadoContenedor(@Param("contenedor") String contendor, @Param("estadoContenedor") String estadoContenedor, @Param("xml") String xml,
                        @Param("fecha") Date fecha);

        @Modifying
        @Transactional
        @Query(value = "EXEC ACTUALIZAR_DATOSCARGA_VANGUARD :contenedor, :xml, :fecha ;", nativeQuery = true)
        void actualizarDatosDescarga(@Param("contenedor") String contendor, @Param("xml") String xml, @Param("fecha") Date fecha);

        @Modifying
        @Transactional
        @Query(value = "EXEC ACTUALIZAR_CARGASLIBERADAS_VANGUARD :contenedor, :xml, :bl, :fecha ;", nativeQuery = true)
        void actualizarCargasLiberadas(@Param("contenedor") String contendor, @Param("xml") String xml,
                        @Param("bl") String bl, @Param("fecha") Date fecha);


        // =========================================================================
        // NUEVOS MÉTODOS PARA ESTRATEGIA DE RECONCILIACIÓN ASÍNCRONA
        // =========================================================================

        /**
         * 1. Busca los registros de detalle EDI que no tengan asignado un contenedor válido.
         */
        @Query(value = "SELECT * FROM [dbo].[archivos_vanguard_detalle] " +
                        "WHERE [contenedor] IS NULL OR [contenedor] = '' OR [contenedor] = 'N/A';", nativeQuery = true)
        List<ArchivosEdiDetalle> getDetallesPendientesVincular();

        /**
         * 2. Contrasta el BL contra las tablas maestras del sistema propio para encontrar el contenedor real.
         * Se aplica TOP 1 y ORDER BY id DESC para asegurar el último movimiento y manejar registros duplicados limpiamente.
         */
        @Query(value = "SELECT TOP 1 CONCAT(bic.sigla, bic.numero, '-', bic.digito) AS nro_contenedor " +
                        "FROM bl AS b " +
                        "INNER JOIN bl_item AS bi ON bi.bl_nro_bl = b.id " +
                        "INNER JOIN bl_item_contenedor AS bic ON bic.bl_item_id = bi.id " +
                        "WHERE b.nro_bl = :bl " +
                        "ORDER BY b.id DESC;", nativeQuery = true)
        String buscarContenedorPorBl(@Param("bl") String bl);

        /**
         * 3. Ejecuta el UPDATE nativo sobre la fila del detalle EDI identificada por su ID único.
         */
        @Modifying
        @Transactional
        @Query(value = "UPDATE [dbo].[archivos_vanguard_detalle] " +
                        "SET [contenedor] = :contenedorReal " +
                        "WHERE [id] = :idDetalle ;", nativeQuery = true)
        void vincularContenedorADetalle(@Param("idDetalle") Integer idDetalle, @Param("contenedorReal") String contenedorReal);

}
