package com.callcenter.repository;

import com.callcenter.model.AgentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AgentStatusRepository extends JpaRepository<AgentStatus, Long> {

    List<AgentStatus> findByAgent_Id(Long agentId);

    Optional<AgentStatus> findFirstByAgent_IdOrderByStartTimeDesc(Long agentId);

    @Query("SELECT a FROM AgentStatus a WHERE a.agent.id = :agentId AND a.endTime IS NULL")
    Optional<AgentStatus> findCurrentStatusByAgentId(@Param("agentId") Long agentId);

    @Query("SELECT a FROM AgentStatus a WHERE a.status = :status AND a.endTime IS NULL")
    List<AgentStatus> findByCurrentStatus(@Param("status") AgentStatus.Status status);

    @Query("SELECT COUNT(a) FROM AgentStatus a WHERE a.status = 'AVAILABLE' AND a.endTime IS NULL")
    long countAvailableAgents();

    @Query("SELECT COUNT(a) FROM AgentStatus a WHERE a.status = 'BUSY' AND a.endTime IS NULL")
    long countBusyAgents();

    @Query("SELECT a FROM AgentStatus a WHERE a.agent.id = :agentId AND a.startTime >= :startDate AND a.endTime <= :endDate")
    List<AgentStatus> findByAgentIdAndDateRange(@Param("agentId") Long agentId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT a FROM AgentStatus a WHERE a.campaign.id = :campaignId AND a.status = :status AND a.endTime IS NULL")
    List<AgentStatus> findByCampaignIdAndStatus(@Param("campaignId") Long campaignId, @Param("status") AgentStatus.Status status);

    @Query("SELECT a.agent.id FROM AgentStatus a WHERE a.status = 'AVAILABLE' AND a.endTime IS NULL AND (a.campaign.id = :campaignId OR a.campaign IS NULL) ORDER BY a.startTime ASC")
    List<Long> findAvailableAgentIds(@Param("campaignId") Long campaignId);

    @Query("SELECT a FROM AgentStatus a WHERE a.agent.id = :agentId ORDER BY a.startTime DESC")
    List<AgentStatus> findStatusHistory(@Param("agentId") Long agentId);
}
