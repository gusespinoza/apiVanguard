package com.vanguard.wsvanguard.dao;

import java.time.LocalDateTime;
import java.util.List;

import javax.transaction.Transactional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.vanguard.wsvanguard.entity.SftpOutboxMessage;

@Repository
public interface SftpOutboxDao extends JpaRepository<SftpOutboxMessage, Long> {

    @Query("SELECT message.id FROM SftpOutboxMessage message " +
            "WHERE message.status = :status " +
            "AND message.nextAttemptAt <= :nextAttemptAt " +
            "ORDER BY message.createdAt ASC")
    List<Long> buscarIdsPendientes(
            @Param("status") String status,
            @Param("nextAttemptAt") LocalDateTime nextAttemptAt,
            Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE SftpOutboxMessage message " +
            "SET message.status = :processing, " +
            "message.attempts = message.attempts + 1, " +
            "message.claimedAt = :claimedAt, " +
            "message.updatedAt = :claimedAt " +
            "WHERE message.id = :id " +
            "AND message.status = :pending " +
            "AND message.nextAttemptAt <= :claimedAt")
    int reclamarParaEnvio(
            @Param("id") Long id,
            @Param("pending") String pending,
            @Param("processing") String processing,
            @Param("claimedAt") LocalDateTime claimedAt);

    @Modifying
    @Transactional
    @Query("UPDATE SftpOutboxMessage message " +
            "SET message.status = :pending, " +
            "message.attempts = 0, " +
            "message.nextAttemptAt = :now, " +
            "message.claimedAt = null, " +
            "message.lastError = null, " +
            "message.updatedAt = :now " +
            "WHERE message.id = :id " +
            "AND message.status = :failed")
    int prepararReintento(
            @Param("id") Long id,
            @Param("failed") String failed,
            @Param("pending") String pending,
            @Param("now") LocalDateTime now);

    @Modifying
    @Transactional
    @Query("UPDATE SftpOutboxMessage message " +
            "SET message.status = :pending, " +
            "message.claimedAt = null, " +
            "message.nextAttemptAt = :now, " +
            "message.updatedAt = :now " +
            "WHERE message.status = :processing " +
            "AND message.claimedAt < :staleBefore")
    int recuperarEnviosInterrumpidos(
            @Param("processing") String processing,
            @Param("pending") String pending,
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("now") LocalDateTime now);
}
