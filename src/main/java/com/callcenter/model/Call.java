package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "llamadas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Call {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_llamada", unique = true, nullable = false, length = 100)
    private String callId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contacto_id")
    private Contact contact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agente_id")
    private User agent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campana_id")
    private Campaign campaign;

    @Column(name = "numero_telefono", nullable = false, length = 20)
    private String phoneNumber;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private CallStatus status;

    @Column(name = "disposicion", length = 50)
    private String disposition;

    @Column(name = "hora_inicio")
    private LocalDateTime startTime;

    @Column(name = "hora_respuesta")
    private LocalDateTime answerTime;

    @Column(name = "hora_fin")
    private LocalDateTime endTime;

    @Column(name = "duracion")
    private Integer duration;

    @Column(name = "duracion_conversacion")
    private Integer talkDuration;

    @Column(name = "ruta_grabacion", length = 255)
    private String recordingPath;

    @Column(name = "notas", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "id_llamada_sip", length = 200)
    private String sipCallId;

    @Column(name = "causa_colgado", length = 100)
    private String hangupCause;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum CallStatus {
        INITIATED, DIALING, RINGING, ANSWERED, CONNECTED, COMPLETED, FAILED, ABANDONED
    }

    public enum CallDisposition {
        CONTACTED, NO_ANSWER, VOICEMAIL, SALE, NOT_INTERESTED, CALLBACK_SCHEDULED, BUSY, INVALID_NUMBER
    }

    // Helper methods for getting IDs
    public Long getContactId() {
        return contact != null ? contact.getId() : null;
    }

    public void setContactId(Long contactId) {
        // This will be handled through the Contact entity relationship
    }

    public Long getAgentId() {
        return agent != null ? agent.getId() : null;
    }

    public void setAgentId(Long agentId) {
        // This will be handled through the User entity relationship
    }

    public Long getCampaignId() {
        return campaign != null ? campaign.getId() : null;
    }

    public void setCampaignId(Long campaignId) {
        // This will be handled through the Campaign entity relationship
    }
}
