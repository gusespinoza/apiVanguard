package com.vanguard.wsvanguard.service;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Vector;
import java.util.stream.Collectors;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.XML;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;
import org.springframework.integration.sftp.session.SftpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.SftpException;
import com.vanguard.wsvanguard.entity.ArchivosEdiVanguard;
import com.vanguard.wsvanguard.entity.CargaLiberada;
import com.vanguard.wsvanguard.entity.ContenedoresIngresados;
import com.vanguard.wsvanguard.entity.DatosCarga;
import com.vanguard.wsvanguard.dao.VanguardEdiDao;
import com.vanguard.wsvanguard.entity.ArchivosEdiDetalle;
import com.vanguard.wsvanguard.entity.ArchivosEdiItems;
import com.vanguard.wsvanguard.entity.SftpDeliveryStatus;
import com.vanguard.wsvanguard.util.Util;

@Service
public class VanguardService {

    @Autowired
    VanguardEdiDao vanguardEdiDao;

    @Autowired
    Util util;

    @Autowired
    private DefaultSftpSessionFactory sftpSessionFactoryVanguard;

    @Autowired
    private SftpOutboxService sftpOutboxService;

    public void generarDatosDescarga(String empresa, String contenedor) {
        List<Object[]> resultados = this.vanguardEdiDao.getDatosCargasRaw(contenedor);

        if (resultados == null || resultados.isEmpty()) {
            System.out.println("No se encontraron datos de carga");
            return;
        }

        // Mapear Object[] a DatosCarga
        List<DatosCarga> lista = resultados.stream()
                .map(row -> DatosCarga.builder()
                        .bl((String) row[0])
                        .envelopeId((String) row[1])
                        .containerNo((String) row[2])
                        .vlsFileNo((String) row[3])
                        .pieces((Integer) row[4])
                        .contactName((String) row[5])
                        .contactEmail((String) row[6])
                        .itemUniqueId((String) row[7])
                        .senderId((String) row[8])
                        .weight((String) row[9])
                        .volume((String) row[10])
                        .marks((String) row[11])
                        .description((String) row[12])
                        .cfsComments((String) row[13])
                        .fechaEstado((Date) row[14])
                        .build())
                .collect(Collectors.toList());

        StringBuffer xmlCfs = new StringBuffer();

        Date fechaEstadoRaw = lista.get(0).getFechaEstado();
        LocalDateTime fechaEstadoLocal;

        if (fechaEstadoRaw instanceof java.sql.Date) {
            // Si es java.sql.Date, lo pasamos a LocalDate primero
            fechaEstadoLocal = ((java.sql.Date) fechaEstadoRaw).toLocalDate().atStartOfDay();
        } else {
            // Si es java.util.Date normal
            fechaEstadoLocal = fechaEstadoRaw.toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.systemDefault());
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");


        xmlCfs.append("<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n");
        xmlCfs.append("<CFSMANIFEST>\n");

        // Envelope section
        xmlCfs.append("\t<Envelope>\n");
        xmlCfs.append("\t\t<SenderID>").append(empresa.equals("TEXVAL") ? "TEXVAL" : "SEAPORT")
                .append("</SenderID>\n");
        xmlCfs.append("\t\t<ReceiverID>").append(lista.get(0).getSenderId()).append("</ReceiverID>\n");
        xmlCfs.append("\t\t<MessageType>OutTurnDetails</MessageType>\n");
        xmlCfs.append("\t\t<MessageVersion>03.01</MessageVersion>\n");

        xmlCfs.append("\t\t<EnvelopeID>").append(lista.get(0).getEnvelopeId()).append("</EnvelopeID>\n");

        xmlCfs.append("\t\t<TransmissionDate>").append(now.format(dateFormatter)).append("</TransmissionDate>\n");
        xmlCfs.append("\t\t<TransmissionTime>").append(now.format(timeFormatter)).append("</TransmissionTime>\n");
        xmlCfs.append("\t</Envelope>\n");

        // Status sections for each container
        xmlCfs.append("\t<Status>\n");
        xmlCfs.append("\t\t<ContainerNo>").append(contenedor.replace("-", "")).append("</ContainerNo>\n");
        xmlCfs.append("\t\t<VLSFileNo>").append(lista.get(0).getVlsFileNo()).append("</VLSFileNo>\n");
        xmlCfs.append("\t\t<StatusCode>").append("99").append("</StatusCode>\n");
        xmlCfs.append("\t\t<ContactName>").append(empresa.equals("TEXVAL") ? "Julio King" : "Natalia Farias")
                .append("</ContactName>\n");
        xmlCfs.append("\t\t<ContactEmail>").append(empresa.equals("TEXVAL") ? "jking@texval.cl" : "nfarias@seaport.cl")
                .append("</ContactEmail>\n");

        xmlCfs.append("\t\t<StatusDate>").append(fechaEstadoLocal.format(dateFormatter)).append("</StatusDate>\n");
        xmlCfs.append("\t\t<StatusTime>").append(fechaEstadoLocal.format(timeFormatter)).append("</StatusTime>\n");
        xmlCfs.append("\t\t<StatusText>").append(getOutTurnStatusText("99"))
                .append("</StatusText>\n");

        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setGroupingUsed(false);

        // Items section
        for (DatosCarga datosCarga : lista) {
            xmlCfs.append("\t\t<Item>\n");
            xmlCfs.append("\t\t\t<ItemUniqueID>").append(datosCarga.getItemUniqueId())
                    .append("</ItemUniqueID>\n");
            xmlCfs.append("\t\t\t<Pieces>").append(datosCarga.getPieces()).append("</Pieces>\n");

            nf.setMinimumFractionDigits(2);
            nf.setMaximumFractionDigits(2);
            double peso = Double.parseDouble(datosCarga.getWeight());
            xmlCfs.append("\t\t\t<WgtMetric>").append(nf.format(peso)).append("</WgtMetric>\n");

            nf.setMinimumFractionDigits(2);
            nf.setMaximumFractionDigits(2);
            double volu = Double.parseDouble(datosCarga.getVolume());
            xmlCfs.append("\t\t\t<VolMetric>").append(nf.format(volu)).append("</VolMetric>\n");
            xmlCfs.append("\t\t\t<Marks>").append(escapeXml(datosCarga.getMarks())).append("</Marks>\n");
            xmlCfs.append("\t\t\t<Description>").append(escapeXml(datosCarga.getDescription()))
                    .append("</Description>\n");
            xmlCfs.append("\t\t\t<CFS_comments>").append(escapeXml(datosCarga.getCfsComments()))
                    .append("</CFS_comments>\n");
            xmlCfs.append("\t\t</Item>\n");
        }

        xmlCfs.append("\t</Status>\n");
        xmlCfs.append("</CFSMANIFEST>");

        String xmlLimpio = Util.limpiaDiacritics(xmlCfs.toString());

        // Subir al FTP
        subirOutTurnFTP(xmlLimpio, contenedor, now, empresa);

        // Guardar localmente
        guardarOutTurnLocal(xmlLimpio, contenedor, now);

        // ACTUALIZAR BL
        this.vanguardEdiDao.actualizarDatosDescarga(contenedor, xmlLimpio, new Date());

        // Log de éxito
        System.out.println("OutTurnDetails generado exitosamente para contenedor: " + contenedor);
        System.out.println("Total de items procesados: " + lista.size());
    }

    private String getOutTurnStatusText(String statusCode) {
        switch (statusCode) {
            case "99":
                return "Finalization Container";
            case "95":
                return "Partial Outturn";
            case "90":
                return "Complete Outturn";
            case "85":
                return "Damage Assessment";
            case "80":
                return "Inventory Complete";
            default:
                return "Outturn Details - Code: " + statusCode;
        }
    }

    // Método para escapar caracteres XML
    private String escapeXml(String text) {
        if (text == null)
            return "NA";

        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;")
                .replace("\r", "&#x0D;")
                .replace("\n", "&#x0A;");
    }

    // Métodos específicos para OutTurn FTP
    private void subirOutTurnFTP(String xmlContent, String contenedor, LocalDateTime now, String empresa) {
        SftpSession session = null;

        try {
            // Obtener sesión SFTP
            session = sftpSessionFactoryVanguard.getSession();

            String directorioDestino = empresa.equals("TEXVAL") ? "/TEXVAL_to_Vanguard" : "/SEAPORT_to_Vanguard";
            String referencia = contenedor + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String nombreArchivo = "KR_" + referencia + ".xml";
            String rutaCompleta = directorioDestino + "/" + nombreArchivo;

            System.out.println("Subiendo OutTurn a SFTP...");
            System.out.println("Empresa: " + empresa);
            System.out.println("Ruta: " + rutaCompleta);

            // Verificar si existe el directorio, si no existe crearlo
            if (!session.exists(directorioDestino)) {
                System.out.println("Directorio no existe, creando: " + directorioDestino);
                session.mkdir(directorioDestino);
            }

            // Convertir contenido a InputStream y subir
            try (InputStream in = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8))) {
                session.write(in, rutaCompleta);
                System.out.println("Archivo OutTurnDetails subido correctamente: " + rutaCompleta);

            } catch (Exception e) {
                System.err.println("Error al escribir archivo OutTurn: " + e.getMessage());
                e.printStackTrace();
                throw new IOException("Error al escribir archivo OutTurn SFTP: " + e.getMessage(), e);
            }

        } catch (Exception e) {
            System.err.println("Error en conexión SFTP para OutTurn: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error en SFTP OutTurn: " + e.getMessage(), e);
        } finally {
            // Cerrar sesión
            if (session != null && session.isOpen()) {
                try {
                    session.close();
                    System.out.println("Sesión SFTP cerrada");
                } catch (Exception e) {
                    System.err.println("Error al cerrar sesión SFTP: " + e.getMessage());
                }
            }
        }
    }

    private void guardarOutTurnLocal(String xmlContent, String contenedor, LocalDateTime now) {
        try {
            String fechaActual = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            String carpetaDestino = "C:/ftp/aep/van/outturn/" + fechaActual;

            Files.createDirectories(Paths.get(carpetaDestino));

            String referencia = contenedor + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String nombreLocal = carpetaDestino + "/KR_" + referencia + ".xml";

            InputStream copiaLocal = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8));
            Files.copy(copiaLocal, Paths.get(nombreLocal), StandardCopyOption.REPLACE_EXISTING);

            System.out.println("Archivo OutTurnDetails guardado correctamente en: " + nombreLocal);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public SftpDeliveryStatus generarEstadoContenedor(String contenedor, String estadoContenedor, String empresa) {
        List<Object[]> resultados = this.vanguardEdiDao.getContenedoresIngresadosRaw(contenedor, estadoContenedor);
        List<ContenedoresIngresados> lista = new ArrayList<>();

        for (Object[] fila : resultados) {
            ContenedoresIngresados dto = ContenedoresIngresados.builder()
                    .containerNo((String) fila[0])
                    .vlsFileNo((String) fila[1])
                    .contactName((String) fila[2])
                    .contactEmail((String) fila[3])
                    .envelopeId((String) fila[4])
                    .fechaIngreso((java.util.Date) fila[5]) 
                    .senderId((String) fila[6])
                    .build();
            lista.add(dto);
        }

        if (!lista.isEmpty()) {
            StringBuffer xmlCfs = new StringBuffer();

            Date fechaIngresoRaw = lista.get(0).getFechaIngreso();
            LocalDateTime fechaIngLocal;

            if (fechaIngresoRaw instanceof java.sql.Date) {
                // Si es java.sql.Date, lo pasamos a LocalDate primero
                fechaIngLocal = ((java.sql.Date) fechaIngresoRaw).toLocalDate().atStartOfDay();
            } else {
                // Si es java.util.Date normal
                fechaIngLocal = fechaIngresoRaw.toInstant()
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime();
            }
            LocalDateTime now = LocalDateTime.now(ZoneOffset.systemDefault());
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

            xmlCfs.append("<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n");
            xmlCfs.append("<CFSMANIFEST>\n");

            // Envelope section
            xmlCfs.append("\t<Envelope>\n");
            xmlCfs.append("\t\t<SenderID>").append(empresa.equals("TEXVAL") ? "TEXVAL" : "SEAPORT")
                    .append("</SenderID>\n");
            xmlCfs.append("\t\t<ReceiverID>").append(lista.get(0).getSenderId()).append("</ReceiverID>\n");
            xmlCfs.append("\t\t<MessageType>ContainerStatus</MessageType>\n");
            xmlCfs.append("\t\t<MessageVersion>03.01</MessageVersion>\n");
            xmlCfs.append("\t\t<EnvelopeID>").append(lista.get(0).getEnvelopeId()).append("</EnvelopeID>\n");
            xmlCfs.append("\t\t<TransmissionDate>").append(now.format(dateFormatter))
                    .append("</TransmissionDate>\n");
            xmlCfs.append("\t\t<TransmissionTime>").append(now.format(timeFormatter))
                    .append("</TransmissionTime>\n");
            xmlCfs.append("\t</Envelope>\n");

            // Status sections for each container
            for (ContenedoresIngresados contenedorInfo : lista) {
                xmlCfs.append("\t<Status>\n");
                xmlCfs.append("\t\t<ContainerNo>").append(contenedorInfo.getContainerNo().replace("-", ""))
                        .append("</ContainerNo>\n");
                xmlCfs.append("\t\t<VLSFileNo>").append(contenedorInfo.getVlsFileNo()).append("</VLSFileNo>\n");
                xmlCfs.append("\t\t<StatusCode>").append(estadoContenedor).append("</StatusCode>\n");
                xmlCfs.append("\t\t<ContactName>").append(empresa.equals("TEXVAL") ? "Julio King" : "Natalia Farias")
                .append("</ContactName>\n");
                xmlCfs.append("\t\t<ContactEmail>").append(empresa.equals("TEXVAL") ? "jking@texval.cl" : "nfarias@seaport.cl")
                        .append("</ContactEmail>\n");
                xmlCfs.append("\t\t<StatusDate>").append(fechaIngLocal.format(dateFormatter)).append("</StatusDate>\n");
                xmlCfs.append("\t\t<StatusTime>").append(fechaIngLocal.format(timeFormatter)).append("</StatusTime>\n");
                xmlCfs.append("\t\t<StatusText>").append(getStatusText(estadoContenedor)).append("</StatusText>\n");
                xmlCfs.append("\t</Status>\n");
            }

            xmlCfs.append("</CFSMANIFEST>");

            String xmlLimpio = Util.limpiaDiacritics(xmlCfs.toString());

            // Guardar primero una copia local para conservar el XML antes de los efectos externos.
            guardarArchivoLocal(xmlLimpio, contenedor, now);

            String remoteDirectory = empresa.equals("TEXVAL")
                    ? "/TEXVAL_to_Vanguard"
                    : "/SEAPORT_to_Vanguard";
            String fileName = "SR_" + contenedor + "_"
                    + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xml";

            Long deliveryId = sftpOutboxService.registrarEstadoContenedor(
                    contenedor,
                    estadoContenedor,
                    xmlLimpio,
                    fechaIngresoRaw,
                    remoteDirectory,
                    fileName);

            return sftpOutboxService.enviarAhora(deliveryId);
        }

        return null;
    }

    private String getStatusText(String statusCode) {
        switch (statusCode) {
            case "14":
                return "Devanning Schedule";
            case "15":
                return "Arrived at CFS";
            case "18":
                return "Stripped at CFS";
            case "20":
                return "Available at CFS";
            case "21":
                return "Storage starts";
            case "22":
                return "Hazard Storage starts";
            case "24":
                return "Out of CFS";
            default:
                return "Container Return";
        }
    }

    private void guardarArchivoLocal(String xmlContent, String contenedor, LocalDateTime now) {
        try {
            String fechaActual = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            String carpetaDestino = "C:/ftp/aep/van/cfsmanifest/" + fechaActual;

            Files.createDirectories(Paths.get(carpetaDestino));

            String referencia = contenedor + "_" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String nombreLocal = carpetaDestino + "/SR_" + referencia + ".xml";

            InputStream copiaLocal = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8));
            Files.copy(copiaLocal, Paths.get(nombreLocal), StandardCopyOption.REPLACE_EXISTING);

            System.out.println("Archivo CFSMANIFEST guardado correctamente en: " + nombreLocal);

        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la copia local del XML de estado de contenedor.", e);
        }
    }

    public void leerEdi(String empresa) {
        SftpSession session = null;
        System.out.println("Iniciando descarga de archivos SFTP");

        try {
            // 1. Obtener sesión SFTP
            session = sftpSessionFactoryVanguard.getSession();

            // 2. Directorio remoto
            String directorioRemoto = empresa.equals("TEXVAL") ? "/TEXVAL_from_Vanguard" : "/SEAPORT_from_Vanguard";

            System.out.println("Accediendo al directorio: " + directorioRemoto);

            // 3. Verificar si existe el directorio
            if (!session.exists(directorioRemoto)) {
                System.out.println("No existe el directorio: " + directorioRemoto);
                throw new IOException("No se pudo acceder al directorio " + directorioRemoto);
            }

            // 4. Listar archivos en raíz (opcional, para debug)
            String[] roots = session.listNames("/");
            System.out.println("Archivos/Carpetas en raíz:");
            for (String r : roots) {
                System.out.println(" - " + r);
            }

            // 5. Listar archivos XML en el directorio
            String[] archivosSFTP = session.listNames(directorioRemoto);
            if (archivosSFTP == null || archivosSFTP.length == 0) {
                System.out.println("No se encontraron archivos en el directorio");
                return;
            }

            System.out.println("Archivos encontrados: " + archivosSFTP.length);

            // 6. Procesar cada archivo XML
            /*for (String rutaArchivo : archivosSFTP) {
                // Obtener solo el nombre del archivo (sin la ruta completa)
                String nombreArchivo = rutaArchivo.substring(rutaArchivo.lastIndexOf("/") + 1);

                if (!nombreArchivo.toUpperCase().endsWith(".XML")) {
                    continue;
                }

                System.out.println("Procesando archivo: " + nombreArchivo);
                procesarArchivoSFTP(session, directorioRemoto, nombreArchivo);
            }*/

            // 6. Procesar cada archivo XML
            for (String rutaArchivo : archivosSFTP) {
                // Obtener solo el nombre del archivo (sin la ruta completa)
                String nombreArchivo = rutaArchivo.substring(rutaArchivo.lastIndexOf("/") + 1);

                if (!nombreArchivo.toUpperCase().endsWith(".XML")) {
                    continue;
                }

                System.out.println("Procesando archivo: " + nombreArchivo);
                
                // Construimos la ruta remota completa de manera limpia
                String rutaCompletaRemote = directorioRemoto + "/" + nombreArchivo;
                
                // Llamada al método con el nuevo flujo de respaldo, transaccionalidad y borrado seguro
                procesarArchivoDesdeSFTP(session, rutaCompletaRemote, nombreArchivo);
            }

            System.out.println("Proceso completado");

        } catch (IOException e) {
            System.err.println("Error en conexión SFTP: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Error inesperado: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Cerrar sesión SFTP
            if (session != null && session.isOpen()) {
                try {
                    session.close();
                    System.out.println("Sesión SFTP cerrada");
                } catch (Exception e) {
                    System.err.println("Error al cerrar sesión: " + e.getMessage());
                }
            }
        }
    }
    /*
    private void procesarArchivoSFTP(SftpSession session, String directorioRemoto, String nombreArchivo)
            throws IOException {
        String rutaCompleta = directorioRemoto + "/" + nombreArchivo;

        try {
            // 1. Descargar y procesar archivo con try-with-resources
            try (InputStream fileStream = session.readRaw(rutaCompleta)) {
                if (fileStream == null) {
                    throw new IOException("No se pudo obtener el stream para: " + nombreArchivo);
                }

                // 2. Leer y procesar contenido
                String contenido = leerContenidoArchivo(fileStream);
                JSONObject jsonObject = XML.toJSONObject(contenido);
                leerInformacionArchivo(jsonObject, nombreArchivo);

                // 3. Guardar localmente
                guardarArchivoLocal(jsonObject, nombreArchivo);
            }
            // El stream se cierra automáticamente aquí

            // 4. Eliminar archivo remoto
            boolean eliminado = session.remove(rutaCompleta);
            if (!eliminado) {
                System.err.println("Advertencia: No se pudo eliminar " + rutaCompleta);
            } else {
                System.out.println("Archivo procesado y eliminado: " + nombreArchivo);
            }

        } catch (IOException e) {
            System.err.println("Error al procesar archivo " + nombreArchivo + ": " + e.getMessage());
            throw e;
        }
    }
    */

    public void leerEdiLocal(String empresa) {
        System.out.println("Iniciando lectura de archivos EDI desde local");

        try {
            // 1. Definir ruta local
            File carpeta = new File("C:\\FTP\\AEP\\VAN");

            // 2. Validar existencia
            if (!carpeta.exists() || !carpeta.isDirectory()) {
                System.out.println("No se pudo acceder al directorio C:\\FTP\\AEP\\VAN");
                throw new IOException("No se pudo acceder al directorio C:\\FTP\\AEP\\VAN");
            }

            // 3. Listar archivos en "raíz"
            System.out.println("Directorio actual: " + carpeta.getAbsolutePath());
            String[] archivos = carpeta.list();
            System.out.println("Archivos/Carpetas en ruta:");
            for (String r : archivos) {
                System.out.println(" - " + r);
            }

            if (archivos == null || archivos.length == 0) {
                System.out.println("No se encontraron archivos en el directorio");
                return;
            }

            // 4. Procesar cada archivo que termine en Outgoing.xml
            for (String nombreArchivo : archivos) {
                if (!nombreArchivo.toUpperCase().endsWith("OUTGOING.XML"))
                    continue;

                System.out.println("Procesando archivo: " + nombreArchivo);
                procesarArchivoLocal(nombreArchivo);
            }

        } catch (IOException e) {
            System.err.println("Error en lectura local: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /*private void procesarArchivoFTP(FTPClient client, String nombreArchivo) throws IOException {
        InputStream fileStream = null;
        try {
            // 1. Descargar archivo
            fileStream = client.retrieveFileStream(nombreArchivo);
            if (fileStream == null) {
                throw new IOException("No se pudo obtener el stream para: " + nombreArchivo);
            }

            // 2. Leer y procesar contenido
            String contenido = leerContenidoArchivo(fileStream);
            JSONObject jsonObject = XML.toJSONObject(contenido);
            leerInformacionArchivo(jsonObject, nombreArchivo);

            // 3. Guardar localmente
            guardarArchivoLocal(jsonObject, nombreArchivo);

            // 4. Cerrar stream y completar transferencia
            fileStream.close();
            if (!client.completePendingCommand()) {
                throw new IOException("Fallo al completar transferencia para: " + nombreArchivo);
            }

            // 5. Eliminar archivo remoto
            if (!client.deleteFile(nombreArchivo)) {
                System.err.println("Advertencia: No se pudo eliminar " + nombreArchivo);
            }

        } finally {
            if (fileStream != null) {
                try {
                    fileStream.close();
                } catch (IOException e) {}
            }
        }
    }*/

    private String leerContenidoArchivo(InputStream is) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }

    private void procesarArchivoLocal(String nombreArchivo) throws IOException {
        FileInputStream fileStream = null;
        try {
            // 1. Obtener archivo local
            File archivo = new File("C:\\FTP\\AEP\\VAN\\" + nombreArchivo);
            if (!archivo.exists()) {
                throw new IOException("No se pudo encontrar el archivo: " + nombreArchivo);
            }

            // 2. Leer y procesar contenido
            fileStream = new FileInputStream(archivo);
            String contenido = leerContenidoArchivo(fileStream);
            JSONObject jsonObject = XML.toJSONObject(contenido);
            leerInformacionArchivo(jsonObject, nombreArchivo);

            // 3. Guardar localmente (igual que en FTP)
            guardarArchivoLocal(jsonObject, nombreArchivo);

            // 4. (Opcional) Eliminar archivo local, equivalente al delete remoto
            /*
             * if (!archivo.delete()) {
             * System.err.println("Advertencia: No se pudo eliminar el archivo local " +
             * nombreArchivo);
             * }
             */

        } finally {
            if (fileStream != null) {
                try {
                    fileStream.close();
                } catch (IOException e) {
                    /* Ignorar como en la versión original */
                }
            }
        }
    }

    private void guardarArchivoLocal(JSONObject json, String nombreOriginal) throws IOException {
        String nombreLocal = "C:/ftp/ecu/test/" + nombreOriginal.replace(".EDI", ".json");
        Files.write(Paths.get(nombreLocal), json.toString(4).getBytes(StandardCharsets.UTF_8));
        System.out.println("Archivo guardado: " + nombreLocal);
    }

    private void leerInformacionArchivo(JSONObject file, String nombre) {
        try {
            // 1. Guardar archivo principal
            ArchivosEdiVanguard archivo = new ArchivosEdiVanguard();
            archivo.setNombreArchivo(nombre);
            archivo.setMensaje(file.toString());
            archivo.setFechaCr(new Date());
            archivo.setTipoArchivo("DL");

            JSONObject objHeader = file.getJSONObject("CFSMANIFEST")
                    .getJSONObject("Envelope");

            archivo.setFechaTransmision(obtenerValorSeguroDate(objHeader, "TransmissionDate", "Transmissiontime"));
            archivo.setCorreoContacto(obtenerValorSeguro(objHeader, "Contact_email"));
            archivo.setEnvelopeId(obtenerValorSeguro(objHeader, "EnvelopeID"));
            archivo.setNombreContacto(obtenerValorSeguro(objHeader, "Contact_name"));
            archivo.setSenderId(obtenerValorSeguro(objHeader, "SenderID"));

            System.out.println("getCorreoContacto: " + archivo.getCorreoContacto());
            System.out.println("getEnvelopeId: " + archivo.getEnvelopeId());
            System.out.println("getFechaTransmision: " + archivo.getFechaTransmision());
            System.out.println("getMensaje: " + archivo.getMensaje());
            System.out.println("getNombreArchivo: " + archivo.getNombreArchivo());
            System.out.println("getTipoArchivo: " + archivo.getTipoArchivo());
            System.out.println("getFechaCr: " + archivo.getFechaCr());
            System.out.println("getId: " + archivo.getId());
            System.out.println("getId: " + archivo.getSenderId());

            JSONObject objInfo = file.getJSONObject("CFSMANIFEST")
                    .getJSONObject("Master");

            System.out.println("VLSfileno: " + obtenerValorSeguro(objInfo, "VLSfileno"));
            archivo.setVlsFileId(obtenerValorSeguro(objInfo, "VLSfileno"));

            Integer idArchivo = this.vanguardEdiDao.guardarArchivo(archivo);

            System.out.println("ID archivo en tabla: " + idArchivo);

            String contenedor = limpiarTexto(obtenerValorSeguro(objInfo, "Container.Containerno"));
            System.out.println("CONTENEDOR: " + contenedor);

            // 3. Procesar detalles de carga
            JSONArray arregloCargas = file.getJSONObject("CFSMANIFEST")
                    .getJSONObject("Master")
                    .getJSONArray("HBL");

            for (int i = 0; i < arregloCargas.length(); i++) {
                procesarDetalleCarga(arregloCargas.getJSONObject(i), idArchivo, contenedor);
                System.out.println("------  ------  ------  ------  ------  ------  ------  ------");
            }

        } catch (JSONException e) {
            System.err.println("Error al procesar archivo " + nombre + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void procesarDetalleCarga(JSONObject objCarga, Integer idArchivo, String contenedor) throws JSONException {
        System.out.println("[procesarDetalleCarga] idArchivo " + idArchivo);

        ArchivosEdiDetalle detalle = new ArchivosEdiDetalle();
        detalle.setIdArchivo(idArchivo);
        detalle.setContenedor(formatearContenedor(contenedor));
        detalle.setFechaCr(new Date());
        detalle.setBl(obtenerValorSeguro(objCarga, "HBLno"));

        Integer idDetalle = this.vanguardEdiDao.guardarDetalle(detalle);

        // Procesar información de items
        Object itemNode = objCarga.get("Item");

        if (itemNode instanceof JSONArray) {
            this.procesarItems((JSONArray) itemNode, idDetalle);
        } else if (itemNode instanceof JSONObject) {
            JSONArray tempArray = new JSONArray();
            tempArray.put(itemNode);
            this.procesarItems(tempArray, idDetalle);
        } else {
            System.err.println("Item no es arreglo ni objeto. Ignorando...");
        }
    }

    private String formatearContenedor(String contenedor) {
        if (contenedor == null) {
            return null;
        }

        // Limpiar espacios
        String contenedorLimpio = contenedor.trim();

        // Si ya tiene el formato correcto (con guión), retornar tal cual
        if (contenedorLimpio.matches("^[A-Z]{4}\\d{6}-\\d$")) {
            return contenedorLimpio;
        }

        // Si tiene el formato sin guión (ABCD1234567), agregar el guión
        if (contenedorLimpio.matches("^[A-Z]{4}\\d{7}$")) {
            return contenedorLimpio.substring(0, 10) + "-" + contenedorLimpio.substring(10);
        }

        System.err.println("Advertencia: Contenedor con formato inesperado: " + contenedorLimpio);
        return contenedorLimpio;
    }

    private void procesarItems(JSONArray arrItems, Integer idDetalle) throws JSONException {

        ArchivosEdiItems item;

        for (int j = 0; j < arrItems.length(); j++) {
            JSONObject objItem = arrItems.getJSONObject(j);
            item = new ArchivosEdiItems();

            item.setIdDetalle(idDetalle);
            item.setFechaCr(new Date());
            item.setItemId(obtenerValorSeguro(objItem, "Item_uniqueID"));
            Integer itemNumber = objItem.has("Itemnumber") && !objItem.isNull("Itemnumber")
                    ? objItem.getInt("Itemnumber")
                    : null;
            item.setItemNumber(itemNumber);

            Integer pieces = objItem.has("Pieces") && !objItem.isNull("Pieces")
                    ? objItem.getInt("Pieces")
                    : null;
            item.setPieces(pieces);

            BigDecimal wimperial = objItem.has("Wgt_imperial") && !objItem.isNull("Wgt_imperial")
                    ? objItem.getBigDecimal("Wgt_imperial")
                    : null;
            item.setWgtImperial(wimperial);

            BigDecimal wmetric = objItem.has("Wgt_metric") && !objItem.isNull("Wgt_metric")
                    ? objItem.getBigDecimal("Wgt_metric")
                    : null;
            item.setWgtMetric(wmetric);

            BigDecimal vimperial = objItem.has("Vol_imperial") && !objItem.isNull("Vol_imperial")
                    ? objItem.getBigDecimal("Vol_imperial")
                    : null;
            item.setVolImperial(vimperial);

            BigDecimal vmetric = objItem.has("Vol_metric") && !objItem.isNull("Vol_metric")
                    ? objItem.getBigDecimal("Vol_metric")
                    : null;
            item.setVolMetric(vmetric);

            item.setMarks(obtenerValorSeguro(objItem, "Marks"));
            item.setDescription(obtenerValorSeguro(objItem, "Description"));
            item.setCfsComments(obtenerValorSeguro(objItem, "CFS_comments"));

            this.vanguardEdiDao.guardarItem(item);

        }
    }

    // Métodos de utilidad

    /**
     * Limpia texto de caracteres especiales, saltos de línea y espacios
     * innecesarios
     */
    private String limpiarTexto(String texto) {
        if (texto == null)
            return "";

        // 1. Eliminar caracteres de control (excepto tabulaciones)
        String limpio = texto.replaceAll("[\\p{Cntrl}&&[^\t]]", "");

        // 2. Reemplazar múltiples espacios/tabs/saltos de línea por un solo espacio
        limpio = limpio.replaceAll("\\s+", " ");

        // 3. Eliminar espacios al inicio y final
        limpio = limpio.trim();

        // 4. Manejar caracteres especiales específicos del EDI
        limpio = limpio.replaceAll("[^\\p{Print}\\t\\n\\r]", "");

        return limpio;
    }

    /**
     * Obtiene un valor de un JSON de forma segura, evitando NullPointerException
     */
    private String obtenerValorSeguro(JSONObject obj, String path) {
        String[] partes = path.split("\\.");
        try {
            JSONObject current = obj;
            for (int i = 0; i < partes.length - 1; i++) {
                current = current.getJSONObject(partes[i]);
            }
            return limpiarTexto(current.optString(partes[partes.length - 1], "N/A"));
        } catch (JSONException e) {
            return "N/A";
        }
    }

    /**
     * Método auxiliar para verificar la accesibilidad y los permisos de lectura de
     * una carpeta SFTP.
     * Reutiliza el sftpSessionFactoryHillebrand inyectado.
     *
     * @param remotePath La ruta de la carpeta remota a comprobar.
     * @return true si la carpeta es accesible y listable, false en caso contrario.
     */
    public void checkSftpFolder(String folderPath) {

        SftpSession session = sftpSessionFactoryVanguard.getSession();

        try {

            ChannelSftp channel = session.getClientInstance();

            Vector<ChannelSftp.LsEntry> vector = channel.ls(folderPath);

            for (ChannelSftp.LsEntry entry : vector) {
                String filename = entry.getFilename();
                if (!filename.equals(".") && !filename.equals("..")) {
                    System.out.println(filename);
                }
            }
        } catch (SftpException e) {
            System.err.println("Error al listar carpeta SFTP '" + folderPath + "': " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Date obtenerValorSeguroDate(JSONObject obj, String keyDate, String keyTime) {
        try {
            if (!obj.has(keyDate) || !obj.has(keyTime)) {
                System.err.println("No existe fecha u hora en el JSON");
                return null;
            }

            String date = obj.getString(keyDate);
            String time = obj.getString(keyTime);

            String dateTime = date + " " + time; // "2025-08-19 18:53:24"
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            sdf.setLenient(false);

            return sdf.parse(dateTime);

        } catch (Exception e) {
            System.err.println("Error parseando fecha: " + e.getMessage());
            return null;
        }
    }

    public void generarLiberacionCarga(String empresa, String bl) {

        List<Object[]> resultados = this.vanguardEdiDao.getCargasLiberadas(bl);

        if (resultados == null || resultados.isEmpty()) {
            System.out.println("No se encontraron cargas liberadas");
            return;
        }

        // Mapear Object[] a CargaLiberada según orden del SP:
        // 0:bl, 1:envelopeId, 2:containerNo, 3:vlsFileNo, 4:pieces,
        // 5:contactName, 6:contactEmail, 7:itemUniqueId, 8:senderId,
        // 9:patente, 10:marks, 11:fechaSalida
        List<CargaLiberada> lista = resultados.stream()
                .map(row -> {
                    CargaLiberada carga = CargaLiberada.builder()
                            .bl(row[0] != null ? row[0].toString() : null)
                            .envelopeId(row[1] != null ? row[1].toString() : null)
                            .containerNo(row[2] != null ? row[2].toString() : null)
                            .vlsFileNo(row[3] != null ? row[3].toString() : null)
                            .pieces(row[4] != null ? row[4].toString() : null)
                            .contactName(row[5] != null ? row[5].toString() : null)
                            .contactEmail(row[6] != null ? row[6].toString() : null)
                            .itemUniqueId(row[7] != null ? row[7].toString() : null)
                            .senderId(row[8] != null ? row[8].toString() : null)
                            .patente(row[9] != null ? row[9].toString() : null)
                            .marks(row[10] != null ? row[10].toString() : null)
                            .build();

                    if (row[11] != null) {
                        if (row[11] instanceof java.sql.Timestamp) {
                            carga.setFechaSalida(new java.util.Date(((java.sql.Timestamp) row[11]).getTime()));
                        } else if (row[11] instanceof java.sql.Date) {
                            carga.setFechaSalida(new java.util.Date(((java.sql.Date) row[11]).getTime()));
                        } else {
                            carga.setFechaSalida((java.util.Date) row[11]);
                        }
                    }

                    return carga;
                })
                .collect(Collectors.toList());

        StringBuffer xmlCfs = new StringBuffer();
        Date fechaSalida = lista.get(0).getFechaSalida();

        LocalDateTime fechaSalidaLocal = fechaSalida.toInstant()
                .atZone(ZoneOffset.systemDefault())
                .toLocalDateTime();

        String contenedor = lista.get(0).getContainerNo();

        LocalDateTime now = LocalDateTime.now(ZoneOffset.systemDefault());
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        DateTimeFormatter timeShortFormatter = DateTimeFormatter.ofPattern("HH:mm");

        xmlCfs.append("<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n");
        xmlCfs.append("<CFSMANIFEST>\n");

        // Envelope section
        xmlCfs.append("\t<Envelope>\n");
        xmlCfs.append("\t\t<SenderID>").append(empresa.equals("TEXVAL") ? "TEXVAL" : "SEAPORT")
                .append("</SenderID>\n");
        xmlCfs.append("\t\t<ReceiverID>").append(lista.get(0).getSenderId()).append("</ReceiverID>\n");
        xmlCfs.append("\t\t<MessageType>WarehouseRelease</MessageType>\n");
        xmlCfs.append("\t\t<MessageVersion>03.01</MessageVersion>\n");
        xmlCfs.append("\t\t<EnvelopeID>").append(lista.get(0).getEnvelopeId()).append("</EnvelopeID>\n");
        xmlCfs.append("\t\t<TransmissionDate>").append(now.format(dateFormatter))
                .append("</TransmissionDate>\n");
        xmlCfs.append("\t\t<TransmissionTime>").append(now.format(timeFormatter))
                .append("</TransmissionTime>\n");
        xmlCfs.append("\t</Envelope>\n");

        // Container sections
        for (CargaLiberada cargaLiberada : lista) {
            xmlCfs.append("\t<Container>\n");
            xmlCfs.append("\t\t<ContainerNo>").append(cargaLiberada.getContainerNo().replace("-", ""))
                    .append("</ContainerNo>\n");
            xmlCfs.append("\t\t<VLSFileNo>").append(cargaLiberada.getVlsFileNo()).append("</VLSFileNo>\n");

            xmlCfs.append("\t\t<Address>\n");
            xmlCfs.append("\t\t\t<AddressType/>\n");
            xmlCfs.append("\t\t\t<AddressName/>\n");
            xmlCfs.append("\t\t\t<AddressLine1/>\n");
            xmlCfs.append("\t\t\t<AddressLine2/>\n");
            xmlCfs.append("\t\t\t<AddressLine3/>\n");
            xmlCfs.append("\t\t\t<AddressLine4/>\n");
            xmlCfs.append("\t\t\t<AddressLine5/>\n");
            xmlCfs.append("\t\t\t<DriverArrivalDate>").append(fechaSalidaLocal.format(dateFormatter))
                    .append("</DriverArrivalDate>\n");
            xmlCfs.append("\t\t\t<DriverArrivalTime>").append(fechaSalidaLocal.format(timeShortFormatter))
                    .append("</DriverArrivalTime>\n");
            xmlCfs.append("\t\t\t<DriverPickupDate>").append(fechaSalidaLocal.format(dateFormatter))
                    .append("</DriverPickupDate>\n");
            xmlCfs.append("\t\t\t<DriverPickupTime>").append(fechaSalidaLocal.format(timeShortFormatter))
                    .append("</DriverPickupTime>\n");
            xmlCfs.append("\t\t\t<DriverPlateNumber>").append(cargaLiberada.getPatente())
                    .append("</DriverPlateNumber>\n");

            xmlCfs.append("\t\t\t<Item>\n");
            xmlCfs.append("\t\t\t\t<ItemUniqueID>").append(cargaLiberada.getItemUniqueId())
                    .append("</ItemUniqueID>\n");
            xmlCfs.append("\t\t\t\t<Pieces>").append(cargaLiberada.getPieces()).append("</Pieces>\n");
            xmlCfs.append("\t\t\t\t<Marks>").append(escapeXml(cargaLiberada.getMarks())).append("</Marks>\n");
            xmlCfs.append("\t\t\t</Item>\n");

            xmlCfs.append("\t\t</Address>\n");
            xmlCfs.append("\t</Container>\n");
        }

        xmlCfs.append("</CFSMANIFEST>");

        String xmlLimpio = Util.limpiaDiacritics(xmlCfs.toString());

        //subir al ftp
        subirLiberacionCargaFTP(xmlLimpio, contenedor, now, empresa);
        guardarLiberacionCargaLocal(xmlLimpio, contenedor, now);
        this.vanguardEdiDao.actualizarCargasLiberadas(contenedor, xmlLimpio, bl, fechaSalida);

        System.out.println("Liberación de Carga generada exitosamente para contenedor: " + contenedor);
        System.out.println("Total de cargas liberadas procesadas: " + lista.size());
        System.out.println("Fecha de salida utilizada: " + fechaSalidaLocal.format(dateFormatter));
    }

    // Métodos específicos para LiberacionCarga FTP
    private void subirLiberacionCargaFTP(String xmlContent, String contenedor, LocalDateTime now, String empresa) {
        SftpSession session = null;

        try {
            // Obtener sesión SFTP
            session = sftpSessionFactoryVanguard.getSession();

            String directorioDestino = empresa.equals("TEXVAL") ? "/TEXVAL_to_Vanguard" : "/SEAPORT_to_Vanguard";
            String referencia = contenedor + "_" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String nombreArchivo = "RR_" + referencia + ".xml";
            String rutaCompleta = directorioDestino + "/" + nombreArchivo;

            System.out.println("Subiendo LiberacionCarga a SFTP...");
            System.out.println("Empresa: " + empresa);
            System.out.println("Ruta: " + rutaCompleta);

            // Verificar si existe el directorio, si no existe crearlo
            if (!session.exists(directorioDestino)) {
                System.out.println("Directorio no existe, creando: " + directorioDestino);
                session.mkdir(directorioDestino);
            }

            // Convertir contenido a InputStream y subir
            try (InputStream in = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8))) {
                session.write(in, rutaCompleta);
                System.out.println("Archivo LiberacionCarga subido correctamente: " + rutaCompleta);

            } catch (Exception e) {
                System.err.println("Error al escribir archivo LiberacionCarga: " + e.getMessage());
                e.printStackTrace();
                throw new IOException("Error al escribir archivo LiberacionCarga SFTP: " + e.getMessage(), e);
            }

        } catch (Exception e) {
            System.err.println("Error en conexión SFTP para LiberacionCarga: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error en SFTP LiberacionCarga: " + e.getMessage(), e);
        } finally {
            if (session != null && session.isOpen()) {
                try {
                    session.close();
                    System.out.println("Sesión SFTP cerrada");
                } catch (Exception e) {
                    System.err.println("Error al cerrar sesión SFTP: " + e.getMessage());
                }
            }
        }
    }

    private void guardarLiberacionCargaLocal(String xmlContent, String contenedor, LocalDateTime now) {
        try {
            String fechaActual = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            String carpetaDestino = "C:/ftp/aep/van/liberacion/" + fechaActual;

            Files.createDirectories(Paths.get(carpetaDestino));

            String referencia = contenedor + "_LIBERACION_" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String nombreLocal = carpetaDestino + "/RR_" + referencia + ".xml";

            InputStream copiaLocal = new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8));
            Files.copy(copiaLocal, Paths.get(nombreLocal), StandardCopyOption.REPLACE_EXISTING);

            System.out.println("Archivo LiberacionCarga guardado correctamente en: " + nombreLocal);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }



    public void procesarArchivoDesdeSFTP(SftpSession session, String rutaCompletaRemote, String nombreArchivo) {
        String fechaActual = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        
        // Definición de rutas de ciclo de vida local
        String baseDir = "C:/ftp/aep/van/incoming/";
        Path dirProcessing = Paths.get(baseDir + "processing");
        Path dirProcessed  = Paths.get(baseDir + "processed/" + fechaActual);
        Path dirError      = Paths.get(baseDir + "error/" + fechaActual);

        File archivoLocal = null;

        try {
            // 1. Asegurar directorios locales
            Files.createDirectories(dirProcessing);
            Files.createDirectories(dirProcessed);
            Files.createDirectories(dirError);

            // 2. Descargar a carpeta temporal de procesamiento
            archivoLocal = new File(dirProcessing.toFile(), nombreArchivo);
            System.out.println("Descargando archivo remoto para respaldo local: " + nombreArchivo);
            
            try (OutputStream os = new FileOutputStream(archivoLocal)) {
                session.read(rutaCompletaRemote, os);
            }

            // 3. Leer el contenido XML y transformarlo a JSONObject para tu lógica actual
            String contenidoXml = new String(Files.readAllBytes(archivoLocal.toPath()), StandardCharsets.UTF_8);

            // Transformación directa de XML a JSON (Org.json)
            JSONObject jsonEdi = org.json.XML.toJSONObject(contenidoXml); 

            // 4. Ejecutar la persistencia en Base de Datos de manera ATÓMICA
            this.ejecutarPersistenciaTransaccional(jsonEdi, nombreArchivo);

            // 5. Si no hubo excepciones, mover a 'processed' y eliminar del SFTP remoto
            Path rutaProcesado = dirProcessed.resolve(nombreArchivo);
            Files.move(archivoLocal.toPath(), rutaProcesado, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Archivo respaldado exitosamente en HISTÓRICO PROCESADOS: " + rutaProcesado);

            // REGLA DE ORO: Solo eliminamos del SFTP si todo el flujo local terminó bien
            session.remove(rutaCompletaRemote);
            System.out.println("Archivo remoto removido del SFTP con éxito.");

        } catch (Exception e) {
            System.err.println("CRÍTICO: Falló el procesamiento del archivo " + nombreArchivo + ". Motivo: " + e.getMessage());
            e.printStackTrace();

            // 6. Manejo de contingencia: Mover a la carpeta 'error' para no perder el EDI
            if (archivoLocal != null && archivoLocal.exists()) {
                try {
                    Path rutaError = dirError.resolve(nombreArchivo);
                    Files.move(archivoLocal.toPath(), rutaError, StandardCopyOption.REPLACE_EXISTING);
                    System.err.println("Archivo EDI movido a carpeta de resguardo por ERROR: " + rutaError);
                } catch (IOException ioe) {
                    System.err.println("No se pudo mover el archivo a la carpeta de errores: " + ioe.getMessage());
                }
            }
        }
    }


    @Transactional(rollbackFor = Exception.class)
    public void ejecutarPersistenciaTransaccional(JSONObject file, String nombre) throws JSONException {
        // 1. Guardar archivo principal
        ArchivosEdiVanguard archivo = new ArchivosEdiVanguard();
        archivo.setNombreArchivo(nombre);
        archivo.setMensaje(file.toString());
        archivo.setFechaCr(new Date());
        archivo.setTipoArchivo("DL");

        JSONObject objHeader = file.getJSONObject("CFSMANIFEST").getJSONObject("Envelope");

        archivo.setFechaTransmision(obtenerValorSeguroDate(objHeader, "TransmissionDate", "Transmissiontime"));
        archivo.setCorreoContacto(obtenerValorSeguro(objHeader, "Contact_email"));
        archivo.setEnvelopeId(obtenerValorSeguro(objHeader, "EnvelopeID"));
        archivo.setNombreContacto(obtenerValorSeguro(objHeader, "Contact_name"));
        archivo.setSenderId(obtenerValorSeguro(objHeader, "SenderID"));

        JSONObject objInfo = file.getJSONObject("CFSMANIFEST").getJSONObject("Master");
        archivo.setVlsFileId(obtenerValorSeguro(objInfo, "VLSfileno"));

        // Guardar cabecera y recuperar ID asignado por SQL Server
        Integer idArchivo = this.vanguardEdiDao.guardarArchivo(archivo);
        System.out.println("ID archivo maestro persistido temporalmente: " + idArchivo);

        String contenedor = limpiarTexto(obtenerValorSeguro(objInfo, "Container.Containerno"));

        // 3. Procesar detalles de carga (HBL)
        JSONArray arregloCargas = file.getJSONObject("CFSMANIFEST")
                .getJSONObject("Master")
                .getJSONArray("HBL");

        for (int i = 0; i < arregloCargas.length(); i++) {
            // Cualquier excepción lanzada aquí propagará el fallo, interrumpiendo el ciclo 
            // y gatillando el Rollback completo en la BD.
            procesarDetalleCarga(arregloCargas.getJSONObject(i), idArchivo, contenedor);
        }
    }

}
