package com.callcenter.service;

import com.callcenter.dto.AgentStatusDTO;
import com.callcenter.model.AgentStatus;
import com.callcenter.model.User;
import com.callcenter.repository.AgentStatusRepository;
import com.callcenter.repository.UserRepository;
import com.callcenter.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class AgentService {

    private static final Logger logger = LoggerFactory.getLogger(AgentService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AgentStatusRepository agentStatusRepository;

    @Autowired
    private WebSocketService webSocketService;

    public List<User> getAllAgents() {
        return userRepository.findByRole(User.UserRole.AGENT);
    }

    public List<User> getActiveAgents() {
        return userRepository.findByRoleAndActive(User.UserRole.AGENT, true);
    }

    public User getAgentById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found with id: " + id));
    }

    public String getAgentExtension(Long agentId) {
        User agent = getAgentById(agentId);
        if (agent.getSipExtension() == null || agent.getSipExtension().isEmpty()) {
            throw new IllegalStateException("Agent does not have a SIP extension configured");
        }
        return agent.getSipExtension();
    }

    public AgentStatus getCurrentStatus(Long agentId) {
        return agentStatusRepository.findCurrentStatusByAgentId(agentId)
                .orElse(null);
    }

    public List<User> getAvailableAgents() {
        List<Long> availableAgentIds = agentStatusRepository.findAvailableAgentIds(null);
        return userRepository.findAllByIds(availableAgentIds);
    }

    public List<User> getAvailableAgentsForCampaign(Long campaignId) {
        List<Long> availableAgentIds = agentStatusRepository.findAvailableAgentIds(campaignId);
        return userRepository.findAllByIds(availableAgentIds);
    }

    public long countAvailableAgents() {
        return agentStatusRepository.countAvailableAgents();
    }

    public long countBusyAgents() {
        return agentStatusRepository.countBusyAgents();
    }

    @Transactional
    public AgentStatus updateAgentStatus(Long agentId, AgentStatus.Status status, Long campaignId, String reason) {
        logger.info("Updating agent {} status to: {}", agentId, status);

        // Verify agent exists
        User agent = getAgentById(agentId);

        // End current status if exists
        Optional<AgentStatus> currentStatusOpt = agentStatusRepository.findCurrentStatusByAgentId(agentId);
        if (currentStatusOpt.isPresent()) {
            AgentStatus currentStatus = currentStatusOpt.get();
            currentStatus.setEndTime(LocalDateTime.now());
            agentStatusRepository.save(currentStatus);
        }

        // Create new status
        AgentStatus newStatus = new AgentStatus();
        newStatus.setAgentId(agentId);
        newStatus.setStatus(status);
        newStatus.setCampaignId(campaignId);
        newStatus.setStartTime(LocalDateTime.now());
        newStatus.setReason(reason);

        AgentStatus savedStatus = agentStatusRepository.save(newStatus);

        // Notify via WebSocket
        AgentStatusDTO dto = convertToDTO(savedStatus, agent);
        webSocketService.notifyAgentStatus(agentId, status.name(), dto);

        return savedStatus;
    }

    public List<AgentStatus> getAgentStatusHistory(Long agentId) {
        return agentStatusRepository.findStatusHistory(agentId);
    }

    public List<AgentStatus> getAgentStatusByDateRange(Long agentId, LocalDateTime startDate, LocalDateTime endDate) {
        return agentStatusRepository.findByAgentIdAndDateRange(agentId, startDate, endDate);
    }

    public Long calculateTimeInStatus(AgentStatus status) {
        LocalDateTime endTime = status.getEndTime() != null ? status.getEndTime() : LocalDateTime.now();
        return ChronoUnit.SECONDS.between(status.getStartTime(), endTime);
    }

    public User getLeastBusyAgent(Long campaignId) {
        List<AgentStatus> availableStatuses = agentStatusRepository.findByCampaignIdAndStatus(campaignId, AgentStatus.Status.AVAILABLE);

        if (availableStatuses.isEmpty()) {
            return null;
        }

        // Return the agent who has been available the longest
        AgentStatus oldestAvailable = availableStatuses.stream()
                .min((s1, s2) -> s1.getStartTime().compareTo(s2.getStartTime()))
                .orElse(null);

        if (oldestAvailable != null) {
            return getAgentById(oldestAvailable.getAgentId());
        }

        return null;
    }

    private AgentStatusDTO convertToDTO(AgentStatus status, User agent) {
        AgentStatusDTO dto = new AgentStatusDTO();
        dto.setId(status.getId());
        dto.setAgentId(status.getAgentId());
        dto.setStatus(status.getStatus().name());
        dto.setCampaignId(status.getCampaignId());
        dto.setStartTime(status.getStartTime());
        dto.setEndTime(status.getEndTime());
        dto.setReason(status.getReason());
        dto.setAgentName(agent.getFirstName() + " " + agent.getLastName());
        dto.setAgentEmail(agent.getEmail());

        if (status.getEndTime() != null) {
            dto.setDuration(ChronoUnit.SECONDS.between(status.getStartTime(), status.getEndTime()));
        }

        return dto;
    }
}
