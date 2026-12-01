package com.vanguard.wsvanguard.service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import javax.transaction.Transactional;

import org.springframework.data.domain.PageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;
import org.springframework.integration.sftp.session.SftpSession;

import com.vanguard.wsvanguard.dao.SftpOutboxDao;
import com.vanguard.wsvanguard.dao.VanguardEdiDao;
import com.vanguard.wsvanguard.entity.SftpDeliveryStatus;
import com.vanguard.wsvanguard.entity.SftpOutboxMessage;

@Service
public class SftpOutboxService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SftpOutboxService.class);
    private static final String PENDING = "PENDING";
    private static final String PROCESSING = "PROCESSING";
    private static final String SENT = "SENT";
    private static final String FAILED = "FAILED";
    private static final int MAX_ATTEMPTS = 8;

    @Autowired
    private SftpOutboxDao sftpOutboxDao;

    @Autowired
    private VanguardEdiDao vanguardEdiDao;

    @Autowired
    private DefaultSftpSessionFactory sftpSessionFactoryVanguard;

    @Transactional
    public Long registrarEstadoContenedor(
            String contenedor,
            String estadoContenedor,
            String xmlContent,
            java.util.Date fecha,
            String remoteDirectory,
            String fileName) {
        vanguardEdiDao.actualizarEstadoContenedor(contenedor, estadoContenedor, xmlContent, fecha);

        LocalDateTime now = LocalDateTime.now();
        SftpOutboxMessage message = new SftpOutboxMessage();
        message.setFileName(fileName);
        message.setRemoteDirectory(remoteDirectory);
        message.setXmlContent(xmlContent);
        message.setStatus(PENDING);
        message.setAttempts(0);
        message.setNextAttemptAt(now);
        message.setCreatedAt(now);
        message.setUpdatedAt(now);

        return sftpOutboxDao.save(message).getId();
    }

    public SftpDeliveryStatus enviarAhora(Long id) {
        intentarEnvio(id);
        return obtenerEstado(id);
    }

    public SftpDeliveryStatus obtenerEstado(Long id) {
        return convertir(obtenerMensaje(id));
    }

    public SftpDeliveryStatus reintentar(Long id) {
        LocalDateTime now = LocalDateTime.now();
        if (sftpOutboxDao.prepararReintento(id, FAILED, PENDING, now) != 1) {
            obtenerMensaje(id);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se pueden reintentar envíos con estado FAILED.");
        }

        intentarEnvio(id);
        return obtenerEstado(id);
    }

    public void reintentarPendientes() {
        LocalDateTime now = LocalDateTime.now();
        int recovered = sftpOutboxDao.recuperarEnviosInterrumpidos(
                PROCESSING, PENDING, now.minusMinutes(5), now);
        if (recovered > 0) {
            LOGGER.warn("Se recuperaron {} envíos SFTP que quedaron en PROCESSING.", recovered);
        }

        List<Long> pendingIds = sftpOutboxDao.buscarIdsPendientes(PENDING, now, PageRequest.of(0, 50));
        for (Long id : pendingIds) {
            intentarEnvio(id);
        }
    }

    private void intentarEnvio(Long id) {
        LocalDateTime now = LocalDateTime.now();
        if (sftpOutboxDao.reclamarParaEnvio(id, PENDING, PROCESSING, now) != 1) {
            return;
        }

        SftpOutboxMessage message = obtenerMensaje(id);
        SftpSession session = null;
        Exception sendError = null;

        try {
            session = sftpSessionFactoryVanguard.getSession();
            String remotePath = message.getRemoteDirectory() + "/" + message.getFileName();
            try (InputStream input = new ByteArrayInputStream(
                    message.getXmlContent().getBytes(StandardCharsets.UTF_8))) {
                session.write(input, remotePath);
            }
        } catch (Exception e) {
            sendError = e;
        } finally {
            try {
                if (session != null && session.isOpen()) {
                    session.close();
                }
            } catch (Exception closeError) {
                LOGGER.warn("No se pudo cerrar la sesión SFTP del envío {}: {}", id, closeError.getMessage());
            }
        }

        if (sendError == null) {
            message.setStatus(SENT);
            message.setSentAt(LocalDateTime.now());
            message.setLastError(null);
            message.setNextAttemptAt(null);
            message.setClaimedAt(null);
            message.setUpdatedAt(message.getSentAt());
            sftpOutboxDao.save(message);
            LOGGER.info("Envío SFTP {} completado: {}/{}", id,
                    message.getRemoteDirectory(), message.getFileName());
        } else {
            registrarFallo(message, sendError);
        }
    }

    private void registrarFallo(SftpOutboxMessage message, Exception error) {
        LocalDateTime now = LocalDateTime.now();
        String errorMessage = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        if (errorMessage.length() > 2000) {
            errorMessage = errorMessage.substring(0, 2000);
        }

        message.setLastError(errorMessage);
        message.setClaimedAt(null);
        message.setUpdatedAt(now);

        if (message.getAttempts() >= MAX_ATTEMPTS) {
            message.setStatus(FAILED);
            message.setNextAttemptAt(null);
            LOGGER.error("Envío SFTP {} agotó los {} intentos. Destino: {}/{}",
                    message.getId(), MAX_ATTEMPTS, message.getRemoteDirectory(), message.getFileName(), error);
        } else {
            long delayMinutes = Math.min(30L, 1L << Math.min(message.getAttempts() - 1, 5));
            message.setStatus(PENDING);
            message.setNextAttemptAt(now.plusMinutes(delayMinutes));
            LOGGER.warn("Falló el envío SFTP {}. Reintento {} programado para {}. Destino: {}/{}",
                    message.getId(), message.getAttempts(), message.getNextAttemptAt(),
                    message.getRemoteDirectory(), message.getFileName(), error);
        }

        sftpOutboxDao.save(message);
    }

    private SftpOutboxMessage obtenerMensaje(Long id) {
        return sftpOutboxDao.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe el envío SFTP " + id + "."));
    }

    private SftpDeliveryStatus convertir(SftpOutboxMessage message) {
        return new SftpDeliveryStatus(
                message.getId(),
                message.getFileName(),
                message.getRemoteDirectory() + "/" + message.getFileName(),
                message.getStatus(),
                message.getAttempts(),
                message.getNextAttemptAt(),
                message.getSentAt(),
                message.getLastError());
    }
}
