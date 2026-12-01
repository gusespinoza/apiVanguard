package com.vanguard.wsvanguard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.integration.sftp.session.DefaultSftpSessionFactory;
import org.springframework.integration.sftp.session.SftpSession;

import com.vanguard.wsvanguard.dao.SftpOutboxDao;
import com.vanguard.wsvanguard.dao.VanguardEdiDao;
import com.vanguard.wsvanguard.entity.SftpDeliveryStatus;
import com.vanguard.wsvanguard.entity.SftpOutboxMessage;

@ExtendWith(MockitoExtension.class)
class SftpOutboxServiceTest {

    @Mock
    private SftpOutboxDao sftpOutboxDao;

    @Mock
    private VanguardEdiDao vanguardEdiDao;

    @Mock
    private DefaultSftpSessionFactory sftpSessionFactoryVanguard;

    @InjectMocks
    private SftpOutboxService sftpOutboxService;

    @Test
    void registersDatabaseUpdateBeforeOutboxMessage() {
        Date fecha = new Date();
        when(sftpOutboxDao.save(any(SftpOutboxMessage.class))).thenAnswer(invocation -> {
            SftpOutboxMessage message = invocation.getArgument(0);
            message.setId(42L);
            return message;
        });

        Long id = sftpOutboxService.registrarEstadoContenedor(
                "CPGU9000706-7", "15", "<CFSMANIFEST/>", fecha,
                "/TEXVAL_to_Vanguard", "SR_CPGU9000706-7_20261201100000.xml");

        assertEquals(Long.valueOf(42L), id);
        InOrder order = inOrder(vanguardEdiDao, sftpOutboxDao);
        order.verify(vanguardEdiDao).actualizarEstadoContenedor(
                "CPGU9000706-7", "15", "<CFSMANIFEST/>", fecha);
        order.verify(sftpOutboxDao).save(any(SftpOutboxMessage.class));
    }

    @Test
    void failedSftpAttemptIsPersistedForRetry() {
        SftpOutboxMessage message = pendingMessage();
        when(sftpOutboxDao.reclamarParaEnvio(
                eq(7L), eq("PENDING"), eq("PROCESSING"), any(LocalDateTime.class))).thenReturn(1);
        when(sftpOutboxDao.findById(7L)).thenReturn(Optional.of(message));
        when(sftpSessionFactoryVanguard.getSession())
                .thenThrow(new IllegalStateException("SFTP unavailable"));
        when(sftpOutboxDao.save(any(SftpOutboxMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SftpDeliveryStatus status = sftpOutboxService.enviarAhora(7L);

        assertEquals("PENDING", status.getStatus());
        assertEquals(1, status.getAttempts());
        assertEquals("SFTP unavailable", status.getLastError());
        assertNotNull(status.getNextAttemptAt());
        assertTrue(status.getNextAttemptAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void successfulSftpAttemptIsMarkedSent() throws Exception {
        SftpOutboxMessage message = pendingMessage();
        SftpSession session = org.mockito.Mockito.mock(SftpSession.class);
        when(sftpOutboxDao.reclamarParaEnvio(
                eq(7L), eq("PENDING"), eq("PROCESSING"), any(LocalDateTime.class))).thenReturn(1);
        when(sftpOutboxDao.findById(7L)).thenReturn(Optional.of(message));
        when(sftpSessionFactoryVanguard.getSession()).thenReturn(session);
        when(session.isOpen()).thenReturn(false);
        when(sftpOutboxDao.save(any(SftpOutboxMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SftpDeliveryStatus status = sftpOutboxService.enviarAhora(7L);

        assertEquals("SENT", status.getStatus());
        assertEquals(1, status.getAttempts());
        assertNotNull(status.getSentAt());
        verify(session).write(any(InputStream.class), eq("/TEXVAL_to_Vanguard/SR_container.xml"));
    }

    private SftpOutboxMessage pendingMessage() {
        SftpOutboxMessage message = new SftpOutboxMessage();
        message.setId(7L);
        message.setFileName("SR_container.xml");
        message.setRemoteDirectory("/TEXVAL_to_Vanguard");
        message.setXmlContent("<CFSMANIFEST/>");
        message.setStatus("PROCESSING");
        message.setAttempts(1);
        message.setNextAttemptAt(LocalDateTime.now().minusMinutes(1));
        message.setCreatedAt(LocalDateTime.now().minusMinutes(2));
        message.setUpdatedAt(LocalDateTime.now());
        message.setClaimedAt(LocalDateTime.now());
        return message;
    }
}
