package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "contacts")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id", nullable = false)
    private Campaign campaign;

    @Column(name = "first_name", length = 50)
    private String firstName;

    @Column(name = "last_name", length = 50)
    private String lastName;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(length = 100)
    private String email;

    @Column(length = 20)
    @Enumerated(EnumType.STRING)
    private ContactStatus status = ContactStatus.PENDING;

    @Column(name = "last_call_date")
    private LocalDateTime lastCallDate;

    @Column
    private Integer attempts = 0;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "schedule_callback")
    private LocalDateTime scheduleCallback;

    @Column(name = "time_zone", length = 50)
    private String timeZone;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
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
