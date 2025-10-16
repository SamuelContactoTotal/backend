package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "calls")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Call {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "call_id", unique = true, nullable = false, length = 100)
    private String callId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_id")
    private Contact contact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private User agent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private CallStatus status;

    @Column(length = 50)
    private String disposition;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "answer_time")
    private LocalDateTime answerTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column
    private Integer duration;

    @Column(name = "talk_duration")
    private Integer talkDuration;

    @Column(name = "recording_path", length = 255)
    private String recordingPath;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "sip_call_id", length = 200)
    private String sipCallId;

    @Column(name = "hangup_cause", length = 100)
    private String hangupCause;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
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
