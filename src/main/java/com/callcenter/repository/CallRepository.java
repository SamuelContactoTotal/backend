package com.callcenter.repository;

import com.callcenter.model.Call;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CallRepository extends JpaRepository<Call, Long> {

    Optional<Call> findByCallId(String callId);

    Optional<Call> findBySipCallId(String sipCallId);

    List<Call> findByAgent_Id(Long agentId);

    Page<Call> findByAgent_Id(Long agentId, Pageable pageable);

    List<Call> findByCampaign_Id(Long campaignId);

    Page<Call> findByCampaign_Id(Long campaignId, Pageable pageable);

    List<Call> findByContact_Id(Long contactId);

    List<Call> findByStatus(Call.CallStatus status);

    @Query("SELECT c FROM Call c WHERE c.agent.id = :agentId AND c.status IN :statuses")
    List<Call> findByAgentIdAndStatusIn(@Param("agentId") Long agentId, @Param("statuses") List<Call.CallStatus> statuses);

    @Query("SELECT c FROM Call c WHERE c.campaign.id = :campaignId AND c.status IN :statuses")
    List<Call> findByCampaignIdAndStatusIn(@Param("campaignId") Long campaignId, @Param("statuses") List<Call.CallStatus> statuses);

    @Query("SELECT c FROM Call c WHERE c.startTime >= :startDate AND c.startTime <= :endDate")
    List<Call> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT c FROM Call c WHERE c.agent.id = :agentId AND c.startTime >= :startDate AND c.startTime <= :endDate")
    List<Call> findByAgentIdAndDateRange(@Param("agentId") Long agentId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(c) FROM Call c WHERE c.campaign.id = :campaignId AND c.status = :status")
    long countByCampaignIdAndStatus(@Param("campaignId") Long campaignId, @Param("status") Call.CallStatus status);

    @Query("SELECT AVG(c.duration) FROM Call c WHERE c.campaign.id = :campaignId AND c.status = 'COMPLETED' AND c.duration > 0")
    Double getAverageDurationByCampaign(@Param("campaignId") Long campaignId);

    @Query("SELECT AVG(c.talkDuration) FROM Call c WHERE c.campaign.id = :campaignId AND c.status = 'COMPLETED' AND c.talkDuration > 0")
    Double getAverageTalkDurationByCampaign(@Param("campaignId") Long campaignId);

    @Query("SELECT c FROM Call c WHERE c.campaign.id = :campaignId AND c.status = 'COMPLETED' ORDER BY c.startTime DESC")
    List<Call> findRecentCompletedCalls(@Param("campaignId") Long campaignId, Pageable pageable);

    @Query("SELECT COUNT(c) FROM Call c WHERE c.campaign.id = :campaignId AND c.status = 'ANSWERED'")
    long countAnsweredCallsByCampaign(@Param("campaignId") Long campaignId);

    @Query("SELECT COUNT(c) FROM Call c WHERE c.campaign.id = :campaignId AND c.status = 'ABANDONED'")
    long countAbandonedCallsByCampaign(@Param("campaignId") Long campaignId);

    @Query("SELECT COUNT(c) FROM Call c WHERE c.campaign.id = :campaignId AND (c.status = 'DIALING' OR c.status = 'RINGING')")
    long countInProgressCallsByCampaign(@Param("campaignId") Long campaignId);

    @Query("SELECT c FROM Call c WHERE c.startTime >= :today ORDER BY c.startTime DESC")
    List<Call> findCallsToday(@Param("today") LocalDateTime today);

    @Query("SELECT COUNT(c) FROM Call c WHERE c.startTime >= :today")
    long countCallsToday(@Param("today") LocalDateTime today);

    @Query("SELECT c FROM Call c WHERE c.agent.id = :agentId ORDER BY c.startTime DESC")
    List<Call> findRecentCallsByAgent(@Param("agentId") Long agentId, Pageable pageable);

    @Query("SELECT COUNT(c) FROM Call c WHERE c.campaign.id = :campaignId")
    long countByCampaignId(@Param("campaignId") Long campaignId);
}
