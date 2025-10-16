package com.callcenter.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "agent_status")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false)
    private User agent;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Status status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime = LocalDateTime.now();

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(length = 100)
    private String reason;

    public enum Status {
        OFFLINE, AVAILABLE, BUSY, BREAK, AFTER_CALL_WORK
    }

    // Helper methods for getting IDs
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
