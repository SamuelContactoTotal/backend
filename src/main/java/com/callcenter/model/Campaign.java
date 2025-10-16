package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "campaigns")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private CampaignStatus status;

    @Column(name = "dial_mode", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private DialMode dialMode;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "max_attempts")
    private Integer maxAttempts = 3;

    @Column(name = "retry_interval")
    private Integer retryInterval = 60;

    @Column(name = "caller_id", length = 20)
    private String callerId;

    @Column(precision = 3, scale = 2)
    private BigDecimal aggressiveness = new BigDecimal("1.20");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum CampaignStatus {
        DRAFT, ACTIVE, PAUSED, COMPLETED
    }

    public enum DialMode {
        MANUAL, PROGRESSIVE, PREDICTIVE
    }
}
