package com.dispatch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "message_log")
public class MessageLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String channel;
    private String receiver;
    private String messageType;
    @Column(columnDefinition = "TEXT")
    private String content;
    private String status;
    private String errorMessage;
    private Long relatedRequestId;
    private LocalDateTime createdAt;
}
