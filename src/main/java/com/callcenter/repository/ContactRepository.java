package com.callcenter.repository;

import com.callcenter.model.Contact;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ContactRepository extends JpaRepository<Contact, Long> {

    List<Contact> findByCampaign_Id(Long campaignId);

    Page<Contact> findByCampaign_Id(Long campaignId, Pageable pageable);

    List<Contact> findByCampaign_IdAndStatus(Long campaignId, Contact.ContactStatus status);

    Page<Contact> findByCampaign_IdAndStatus(Long campaignId, Contact.ContactStatus status, Pageable pageable);

    @Query("SELECT c FROM Contact c WHERE c.campaign.id = :campaignId AND c.status = 'PENDING' AND c.attempts < :maxAttempts ORDER BY c.id ASC")
    List<Contact> findPendingContacts(@Param("campaignId") Long campaignId, @Param("maxAttempts") Integer maxAttempts, Pageable pageable);

    @Query("SELECT c FROM Contact c WHERE c.campaign.id = :campaignId AND c.status = 'PENDING' AND c.attempts < :maxAttempts AND (c.scheduleCallback IS NULL OR c.scheduleCallback <= :now) ORDER BY c.id ASC")
    List<Contact> findReadyToCallContacts(@Param("campaignId") Long campaignId, @Param("maxAttempts") Integer maxAttempts, @Param("now") LocalDateTime now, Pageable pageable);

    @Query("SELECT COUNT(c) FROM Contact c WHERE c.campaign.id = :campaignId AND c.status = :status")
    long countByCampaignIdAndStatus(@Param("campaignId") Long campaignId, @Param("status") Contact.ContactStatus status);

    @Query("SELECT COUNT(c) FROM Contact c WHERE c.campaign.id = :campaignId")
    long countByCampaignId(@Param("campaignId") Long campaignId);

    List<Contact> findByPhoneNumber(String phoneNumber);

    @Query("SELECT c FROM Contact c WHERE c.campaign.id = :campaignId AND (c.firstName LIKE %:searchTerm% OR c.lastName LIKE %:searchTerm% OR c.phoneNumber LIKE %:searchTerm%)")
    Page<Contact> searchContacts(@Param("campaignId") Long campaignId, @Param("searchTerm") String searchTerm, Pageable pageable);
}
