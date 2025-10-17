package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "contactos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campana_id", nullable = false)
    private Campaign campaign;

    @Column(name = "nombre", length = 50)
    private String firstName;

    @Column(name = "apellido", length = 50)
    private String lastName;

    @Column(name = "numero_telefono", nullable = false, length = 20)
    private String phoneNumber;

    @Column(length = 100)
    private String email;

    @Column(length = 20)
    @Enumerated(EnumType.STRING)
    private ContactStatus status = ContactStatus.PENDING;

    @Column(name = "fecha_ultima_llamada")
    private LocalDateTime lastCallDate;

    @Column(name = "intentos")
    private Integer attempts = 0;

    @Column(name = "notas", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "programar_devolucion")
    private LocalDateTime scheduleCallback;

    @Column(name = "zona_horaria", length = 50)
    private String timeZone;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "actualizado_en")
    private LocalDateTime updatedAt;

    public enum ContactStatus {
        PENDING, CONTACTED, NO_ANSWER, BUSY, INVALID, DO_NOT_CALL
    }

    public String getFullName() {
        return (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
    }

    // Helper methods for getting IDs
    public Long getCampaignId() {
        return campaign != null ? campaign.getId() : null;
    }

    public void setCampaignId(Long campaignId) {
        // This will be handled through the Campaign entity relationship
    }
}
