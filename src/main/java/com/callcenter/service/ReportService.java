package com.callcenter.service;

import com.callcenter.dto.StatisticsDTO;
import com.callcenter.model.Call;
import com.callcenter.repository.AgentStatusRepository;
import com.callcenter.repository.CallRepository;
import com.callcenter.repository.CampaignRepository;
import com.callcenter.repository.ContactRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);

    @Autowired
    private CallRepository callRepository;

    @Autowired
    private CampaignRepository campaignRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private AgentStatusRepository agentStatusRepository;

    public StatisticsDTO getDashboardStatistics() {
        logger.debug("Generating dashboard statistics");

        LocalDateTime today = LocalDate.now().atStartOfDay();

        // Basic counts
        long totalCalls = callRepository.count();
        long callsToday = callRepository.countCallsToday(today);
        long answeredCalls = callRepository.findAll().stream()
                .filter(c -> "ANSWERED".equals(c.getStatus()) || "COMPLETED".equals(c.getStatus()))
                .count();
        long failedCalls = callRepository.findAll().stream()
                .filter(c -> "FAILED".equals(c.getStatus()))
                .count();
        long abandonedCalls = callRepository.findAll().stream()
                .filter(c -> "ABANDONED".equals(c.getStatus()))
                .count();

        // Agent counts
        long availableAgents = agentStatusRepository.countAvailableAgents();
        long busyAgents = agentStatusRepository.countBusyAgents();

        // Campaign count
        long activeCampaigns = campaignRepository.countActiveCampaigns();

        // Calculate averages
        Double averageDuration = callRepository.findAll().stream()
                .filter(c -> c.getDuration() != null && c.getDuration() > 0)
                .mapToInt(Call::getDuration)
                .average()
                .orElse(0.0);

        Double averageTalkDuration = callRepository.findAll().stream()
                .filter(c -> c.getTalkDuration() != null && c.getTalkDuration() > 0)
                .mapToInt(Call::getTalkDuration)
                .average()
                .orElse(0.0);

        // Calculate rates
        double contactRate = totalCalls > 0 ? (double) answeredCalls / totalCalls * 100 : 0.0;
        double abandonmentRate = totalCalls > 0 ? (double) abandonedCalls / totalCalls * 100 : 0.0;

        return StatisticsDTO.builder()
                .totalCalls(totalCalls)
                .callsToday(callsToday)
                .answeredCalls(answeredCalls)
                .failedCalls(failedCalls)
                .abandonedCalls(abandonedCalls)
                .availableAgents(availableAgents)
                .busyAgents(busyAgents)
                .activeCampaigns(activeCampaigns)
                .averageDuration(averageDuration)
                .averageTalkDuration(averageTalkDuration)
                .contactRate(contactRate)
                .abandonmentRate(abandonmentRate)
                .build();
    }

    public Map<String, Long> getCallsByHour(LocalDate date) {
        logger.debug("Generating calls by hour for date: {}", date);

        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();

        List<Call> calls = callRepository.findByDateRange(startOfDay, endOfDay);

        Map<String, Long> callsByHour = new HashMap<>();
        DateTimeFormatter hourFormatter = DateTimeFormatter.ofPattern("HH:00");

        // Initialize all hours
        for (int i = 0; i < 24; i++) {
            callsByHour.put(String.format("%02d:00", i), 0L);
        }

        // Count calls per hour
        calls.forEach(call -> {
            if (call.getStartTime() != null) {
                String hour = call.getStartTime().format(hourFormatter);
                callsByHour.put(hour, callsByHour.getOrDefault(hour, 0L) + 1);
            }
        });

        return callsByHour;
    }

    public Map<String, Long> getCallsByHourForCampaign(Long campaignId, LocalDate date) {
        logger.debug("Generating calls by hour for campaign: {} and date: {}", campaignId, date);

        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();

        List<Call> calls = callRepository.findByDateRange(startOfDay, endOfDay).stream()
                .filter(call -> call.getCampaignId().equals(campaignId))
                .collect(Collectors.toList());

        Map<String, Long> callsByHour = new HashMap<>();
        DateTimeFormatter hourFormatter = DateTimeFormatter.ofPattern("HH:00");

        // Initialize all hours
        for (int i = 0; i < 24; i++) {
            callsByHour.put(String.format("%02d:00", i), 0L);
        }

        // Count calls per hour
        calls.forEach(call -> {
            if (call.getStartTime() != null) {
                String hour = call.getStartTime().format(hourFormatter);
                callsByHour.put(hour, callsByHour.getOrDefault(hour, 0L) + 1);
            }
        });

        return callsByHour;
    }

    public Map<String, Long> getCallsByDisposition() {
        logger.debug("Generating calls by disposition");

        List<Call> calls = callRepository.findAll();

        return calls.stream()
                .filter(call -> call.getDisposition() != null && !call.getDisposition().isEmpty())
                .collect(Collectors.groupingBy(Call::getDisposition, Collectors.counting()));
    }

    public Map<String, Object> getAgentPerformance(Long agentId, LocalDateTime startDate, LocalDateTime endDate) {
        logger.debug("Generating agent performance for agent: {} from {} to {}", agentId, startDate, endDate);

        List<Call> calls = callRepository.findByAgentIdAndDateRange(agentId, startDate, endDate);

        Map<String, Object> performance = new HashMap<>();
        performance.put("totalCalls", calls.size());
        performance.put("answeredCalls", calls.stream()
                .filter(c -> "ANSWERED".equals(c.getStatus()) || "COMPLETED".equals(c.getStatus()))
                .count());
        performance.put("failedCalls", calls.stream()
                .filter(c -> "FAILED".equals(c.getStatus()))
                .count());

        int totalTalkTime = calls.stream()
                .filter(c -> c.getTalkDuration() != null)
                .mapToInt(Call::getTalkDuration)
                .sum();
        performance.put("totalTalkTime", totalTalkTime);

        double avgTalkTime = calls.stream()
                .filter(c -> c.getTalkDuration() != null && c.getTalkDuration() > 0)
                .mapToInt(Call::getTalkDuration)
                .average()
                .orElse(0.0);
        performance.put("averageTalkTime", avgTalkTime);

        // Count by disposition
        Map<String, Long> dispositions = calls.stream()
                .filter(call -> call.getDisposition() != null && !call.getDisposition().isEmpty())
                .collect(Collectors.groupingBy(Call::getDisposition, Collectors.counting()));
        performance.put("dispositions", dispositions);

        return performance;
    }

    public Map<String, Object> getCampaignStatistics(Long campaignId) {
        logger.debug("Generating campaign statistics for campaign: {}", campaignId);

        Map<String, Object> stats = new HashMap<>();

        // Contact statistics
        long totalContacts = contactRepository.countByCampaignId(campaignId);
        long pendingContacts = contactRepository.countByCampaignIdAndStatus(campaignId, com.callcenter.model.Contact.ContactStatus.PENDING);
        long contactedContacts = contactRepository.countByCampaignIdAndStatus(campaignId, com.callcenter.model.Contact.ContactStatus.CONTACTED);
        long noAnswerContacts = contactRepository.countByCampaignIdAndStatus(campaignId, com.callcenter.model.Contact.ContactStatus.NO_ANSWER);
        long busyContacts = contactRepository.countByCampaignIdAndStatus(campaignId, com.callcenter.model.Contact.ContactStatus.BUSY);
        long invalidContacts = contactRepository.countByCampaignIdAndStatus(campaignId, com.callcenter.model.Contact.ContactStatus.INVALID);

        stats.put("totalContacts", totalContacts);
        stats.put("pendingContacts", pendingContacts);
        stats.put("contactedContacts", contactedContacts);
        stats.put("noAnswerContacts", noAnswerContacts);
        stats.put("busyContacts", busyContacts);
        stats.put("invalidContacts", invalidContacts);

        // Call statistics
        long totalCalls = callRepository.findByCampaign_Id(campaignId).size();
        long answeredCalls = callRepository.countAnsweredCallsByCampaign(campaignId);
        long abandonedCalls = callRepository.countAbandonedCallsByCampaign(campaignId);
        long inProgressCalls = callRepository.countInProgressCallsByCampaign(campaignId);

        stats.put("totalCalls", totalCalls);
        stats.put("answeredCalls", answeredCalls);
        stats.put("abandonedCalls", abandonedCalls);
        stats.put("inProgressCalls", inProgressCalls);

        // Calculate rates
        double contactRate = totalCalls > 0 ? (double) answeredCalls / totalCalls * 100 : 0.0;
        double abandonmentRate = totalCalls > 0 ? (double) abandonedCalls / totalCalls * 100 : 0.0;
        double successRate = totalContacts > 0 ? (double) contactedContacts / totalContacts * 100 : 0.0;

        stats.put("contactRate", contactRate);
        stats.put("abandonmentRate", abandonmentRate);
        stats.put("successRate", successRate);

        // Average durations
        Double avgDuration = callRepository.getAverageDurationByCampaign(campaignId);
        Double avgTalkDuration = callRepository.getAverageTalkDurationByCampaign(campaignId);

        stats.put("averageDuration", avgDuration != null ? avgDuration : 0.0);
        stats.put("averageTalkDuration", avgTalkDuration != null ? avgTalkDuration : 0.0);

        return stats;
    }

    public List<Map<String, Object>> getAgentPerformanceList(LocalDateTime startDate, LocalDateTime endDate) {
        logger.debug("Generating agent performance list from {} to {}", startDate, endDate);

        List<Call> calls = callRepository.findByDateRange(startDate, endDate);

        Map<Long, List<Call>> callsByAgent = calls.stream()
                .filter(call -> call.getAgentId() != null)
                .collect(Collectors.groupingBy(Call::getAgentId));

        return callsByAgent.entrySet().stream()
                .map(entry -> {
                    Long agentId = entry.getKey();
                    List<Call> agentCalls = entry.getValue();

                    Map<String, Object> performance = new HashMap<>();
                    performance.put("agentId", agentId);
                    performance.put("totalCalls", agentCalls.size());
                    performance.put("answeredCalls", agentCalls.stream()
                            .filter(c -> "ANSWERED".equals(c.getStatus()) || "COMPLETED".equals(c.getStatus()))
                            .count());

                    int totalTalkTime = agentCalls.stream()
                            .filter(c -> c.getTalkDuration() != null)
                            .mapToInt(Call::getTalkDuration)
                            .sum();
                    performance.put("totalTalkTime", totalTalkTime);

                    return performance;
                })
                .collect(Collectors.toList());
    }
}
