package com.callcenter.service;

import com.callcenter.dto.CampaignDTO;
import com.callcenter.model.Call;
import com.callcenter.model.Campaign;
import com.callcenter.model.Contact;
import com.callcenter.repository.CallRepository;
import com.callcenter.repository.CampaignRepository;
import com.callcenter.repository.ContactRepository;
import com.callcenter.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CampaignService {

    private static final Logger logger = LoggerFactory.getLogger(CampaignService.class);

    @Autowired
    private CampaignRepository campaignRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private CallRepository callRepository;

    @Autowired
    private WebSocketService webSocketService;

    public List<Campaign> getAllCampaigns() {
        return campaignRepository.findAll();
    }

    public Page<Campaign> getAllCampaigns(Pageable pageable) {
        return campaignRepository.findAll(pageable);
    }

    public Campaign getCampaignById(Long id) {
        return campaignRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Campaign not found with id: " + id));
    }

    @Transactional
    public Campaign createCampaign(Campaign campaign) {
        logger.info("Creating campaign: {}", campaign.getName());
        campaign.setStatus(Campaign.CampaignStatus.DRAFT);
        Campaign savedCampaign = campaignRepository.save(campaign);

        webSocketService.notifyCampaignUpdate(savedCampaign.getId(), "CREATED", savedCampaign);
        return savedCampaign;
    }

    @Transactional
    public Campaign updateCampaign(Long id, Campaign campaignDetails) {
        logger.info("Updating campaign: {}", id);
        Campaign campaign = getCampaignById(id);

        campaign.setName(campaignDetails.getName());
        campaign.setDescription(campaignDetails.getDescription());
        campaign.setDialMode(campaignDetails.getDialMode());
        campaign.setStartDate(campaignDetails.getStartDate());
        campaign.setEndDate(campaignDetails.getEndDate());
        campaign.setMaxAttempts(campaignDetails.getMaxAttempts());
        campaign.setRetryInterval(campaignDetails.getRetryInterval());
        campaign.setCallerId(campaignDetails.getCallerId());
        campaign.setAggressiveness(campaignDetails.getAggressiveness());

        Campaign updatedCampaign = campaignRepository.save(campaign);
        webSocketService.notifyCampaignUpdate(updatedCampaign.getId(), "UPDATED", updatedCampaign);

        return updatedCampaign;
    }

    @Transactional
    public void deleteCampaign(Long id) {
        logger.info("Deleting campaign: {}", id);
        Campaign campaign = getCampaignById(id);

        if (Campaign.CampaignStatus.ACTIVE.equals(campaign.getStatus())) {
            throw new IllegalStateException("Cannot delete an active campaign. Please stop it first.");
        }

        campaignRepository.delete(campaign);
        webSocketService.notifyCampaignUpdate(id, "DELETED", null);
    }

    @Transactional
    public Campaign startCampaign(Long id) {
        logger.info("Starting campaign: {}", id);
        Campaign campaign = getCampaignById(id);

        // Validate campaign can be started
        long contactCount = contactRepository.countByCampaignId(id);
        if (contactCount == 0) {
            throw new IllegalStateException("Cannot start campaign with no contacts");
        }

        campaign.setStatus(Campaign.CampaignStatus.ACTIVE);
        Campaign updatedCampaign = campaignRepository.save(campaign);

        webSocketService.notifyCampaignUpdate(updatedCampaign.getId(), "STARTED", updatedCampaign);
        logger.info("Campaign started: {} with {} contacts", campaign.getName(), contactCount);

        return updatedCampaign;
    }

    @Transactional
    public Campaign pauseCampaign(Long id) {
        logger.info("Pausing campaign: {}", id);
        Campaign campaign = getCampaignById(id);
        campaign.setStatus(Campaign.CampaignStatus.PAUSED);
        Campaign updatedCampaign = campaignRepository.save(campaign);

        webSocketService.notifyCampaignUpdate(updatedCampaign.getId(), "PAUSED", updatedCampaign);
        return updatedCampaign;
    }

    @Transactional
    public Campaign stopCampaign(Long id) {
        logger.info("Stopping campaign: {}", id);
        Campaign campaign = getCampaignById(id);
        campaign.setStatus(Campaign.CampaignStatus.COMPLETED);
        Campaign updatedCampaign = campaignRepository.save(campaign);

        webSocketService.notifyCampaignUpdate(updatedCampaign.getId(), "STOPPED", updatedCampaign);
        return updatedCampaign;
    }

    public CampaignDTO getCampaignStatistics(Long id) {
        Campaign campaign = getCampaignById(id);

        CampaignDTO dto = CampaignDTO.builder()
                .id(campaign.getId())
                .name(campaign.getName())
                .description(campaign.getDescription())
                .status(campaign.getStatus().name())
                .dialMode(campaign.getDialMode().name())
                .startDate(campaign.getStartDate())
                .endDate(campaign.getEndDate())
                .maxAttempts(campaign.getMaxAttempts())
                .retryInterval(campaign.getRetryInterval())
                .callerId(campaign.getCallerId())
                .aggressiveness(campaign.getAggressiveness())
                .createdBy(campaign.getCreatedBy() != null ? campaign.getCreatedBy().getId() : null)
                .createdAt(campaign.getCreatedAt())
                .updatedAt(campaign.getUpdatedAt())
                .build();

        // Calculate statistics
        long totalContacts = contactRepository.countByCampaignId(id);
        long pendingContacts = contactRepository.countByCampaignIdAndStatus(id, Contact.ContactStatus.PENDING);
        long contactedContacts = contactRepository.countByCampaignIdAndStatus(id, Contact.ContactStatus.CONTACTED);
        long totalCalls = callRepository.countByCampaignIdAndStatus(id, Call.CallStatus.COMPLETED) +
                         callRepository.countByCampaignIdAndStatus(id, Call.CallStatus.FAILED);
        long answeredCalls = callRepository.countAnsweredCallsByCampaign(id);

        dto.setTotalContacts(totalContacts);
        dto.setPendingContacts(pendingContacts);
        dto.setContactedContacts(contactedContacts);
        dto.setTotalCalls(totalCalls);
        dto.setAnsweredCalls(answeredCalls);

        // Calculate contact rate
        if (totalCalls > 0) {
            dto.setContactRate((double) answeredCalls / totalCalls * 100);
        } else {
            dto.setContactRate(0.0);
        }

        return dto;
    }

    public List<Campaign> getActiveCampaigns() {
        return campaignRepository.findByStatus(Campaign.CampaignStatus.ACTIVE);
    }

    public List<Campaign> getActiveProgressiveCampaigns() {
        return campaignRepository.findActiveProgressiveCampaigns();
    }

    public List<Campaign> getActivePredictiveCampaigns() {
        return campaignRepository.findActivePredictiveCampaigns();
    }
}
