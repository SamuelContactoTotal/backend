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
@Table(name = "campanas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String name;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private CampaignStatus status;

    @Column(name = "modo_marcado", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private DialMode dialMode;

    @Column(name = "fecha_inicio")
    private LocalDateTime startDate;

    @Column(name = "fecha_fin")
    private LocalDateTime endDate;

    @Column(name = "intentos_maximos")
    private Integer maxAttempts = 3;

    @Column(name = "intervalo_reintento")
    private Integer retryInterval = 60;

    @Column(name = "id_llamante", length = 20)
    private String callerId;

    @Column(name = "agresividad", precision = 3, scale = 2)
    private BigDecimal aggressiveness = new BigDecimal("1.20");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creado_por")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "actualizado_en")
    private LocalDateTime updatedAt;

    public enum CampaignStatus {
        DRAFT, ACTIVE, PAUSED, COMPLETED
    }

    public enum DialMode {
        MANUAL, PROGRESSIVE, PREDICTIVE
    }
}
