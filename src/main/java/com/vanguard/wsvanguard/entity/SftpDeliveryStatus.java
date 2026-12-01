package com.vanguard.wsvanguard.entity;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SftpDeliveryStatus {

    private Long id;
    private String fileName;
    private String remotePath;
    private String status;
    private int attempts;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime sentAt;
    private String lastError;
}
