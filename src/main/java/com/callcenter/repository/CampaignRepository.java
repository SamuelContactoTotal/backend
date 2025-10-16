package com.callcenter.repository;

import com.callcenter.model.Campaign;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    List<Campaign> findByStatus(Campaign.CampaignStatus status);

    List<Campaign> findByDialMode(Campaign.DialMode dialMode);

    List<Campaign> findByStatusAndDialMode(Campaign.CampaignStatus status, Campaign.DialMode dialMode);

    Page<Campaign> findByStatus(Campaign.CampaignStatus status, Pageable pageable);

    @Query("SELECT c FROM Campaign c WHERE c.status = 'ACTIVE' AND c.dialMode = 'PROGRESSIVE'")
    List<Campaign> findActiveProgressiveCampaigns();

    @Query("SELECT c FROM Campaign c WHERE c.status = 'ACTIVE' AND c.dialMode = 'PREDICTIVE'")
    List<Campaign> findActivePredictiveCampaigns();

    @Query("SELECT c FROM Campaign c WHERE c.createdBy = :userId")
    List<Campaign> findByCreatedBy(@Param("userId") Long userId);

    @Query("SELECT COUNT(c) FROM Campaign c WHERE c.status = 'ACTIVE'")
    long countActiveCampaigns();
}
