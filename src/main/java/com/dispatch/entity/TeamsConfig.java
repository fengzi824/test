package com.dispatch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "teams_config")
public class TeamsConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String configKey;
    @Column(columnDefinition = "TEXT")
    private String configValue;
    private String description;
    private LocalDateTime updatedAt;
}
