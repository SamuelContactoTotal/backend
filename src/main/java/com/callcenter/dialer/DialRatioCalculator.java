package com.callcenter.dialer;

import com.callcenter.model.Call;
import com.callcenter.repository.CallRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * DialRatioCalculator
 *
 * Helper class for calculating metrics needed by the predictive dialer:
 * - Contact rate (percentage of calls that are answered)
 * - Abandonment rate (percentage of answered calls that are abandoned)
 * - Average call duration
 * - Predicted time until an agent is free
 */
@Component
public class DialRatioCalculator {

    private static final Logger logger = LoggerFactory.getLogger(DialRatioCalculator.class);

    @Autowired
    private CallRepository callRepository;

    /**
     * Calculate contact rate for a campaign
     * Returns the percentage of calls that are answered (0.0 to 1.0)
     */
    public double calculateContactRate(Long campaignId) {
        List<Call> recentCalls = callRepository.findRecentCompletedCalls(campaignId, Pageable.ofSize(100));

        if (recentCalls.isEmpty()) {
            // Default to 40% if no history
            return 0.40;
        }

        long answeredCalls = recentCalls.stream()
                .filter(call -> "ANSWERED".equals(call.getStatus()) || "COMPLETED".equals(call.getStatus()))
                .count();

        double rate = (double) answeredCalls / recentCalls.size();
        logger.debug("Contact rate for campaign {}: {} ({}/{})", campaignId, rate, answeredCalls, recentCalls.size());

        return rate > 0 ? rate : 0.40; // Minimum 40% to avoid division issues
    }

    /**
     * Calculate abandonment rate for a campaign
     * Returns the percentage of answered calls that had no agent available (0.0 to 1.0)
     */
    public double calculateAbandonmentRate(Long campaignId) {
        long totalCalls = callRepository.countByCampaignId(campaignId);

        if (totalCalls == 0) {
            return 0.0;
        }

        long abandonedCalls = callRepository.countAbandonedCallsByCampaign(campaignId);

        double rate = (double) abandonedCalls / totalCalls;
        logger.debug("Abandonment rate for campaign {}: {} ({}/{})", campaignId, rate, abandonedCalls, totalCalls);

        return rate;
    }

    /**
     * Calculate average call duration for a campaign
     * Returns average duration in seconds
     */
    public double calculateAverageDuration(Long campaignId) {
        Double avgDuration = callRepository.getAverageDurationByCampaign(campaignId);

        if (avgDuration == null || avgDuration == 0) {
            // Default to 180 seconds (3 minutes) if no history
            return 180.0;
        }

        logger.debug("Average duration for campaign {}: {} seconds", campaignId, avgDuration);
        return avgDuration;
    }

    /**
     * Calculate average talk duration for a campaign
     * Returns average talk time in seconds
     */
    public double calculateAverageTalkDuration(Long campaignId) {
        Double avgTalkDuration = callRepository.getAverageTalkDurationByCampaign(campaignId);

        if (avgTalkDuration == null || avgTalkDuration == 0) {
            // Default to 120 seconds (2 minutes) if no history
            return 120.0;
        }

        logger.debug("Average talk duration for campaign {}: {} seconds", campaignId, avgTalkDuration);
        return avgTalkDuration;
    }

    /**
     * Predict time until an agent will be free
     * Based on average talk duration and current busy agents
     */
    public double predictTimeUntilAgentFree(Long campaignId, long busyAgents) {
        if (busyAgents == 0) {
            return 0.0;
        }

        double avgTalkDuration = calculateAverageTalkDuration(campaignId);

        // Simple prediction: assume agents will be free in avgTalkDuration seconds
        // More sophisticated algorithms could track individual agent call start times
        return avgTalkDuration;
    }

    /**
     * Calculate optimal dial ratio
     * Based on available agents, contact rate, and aggressiveness factor
     */
    public int calculateDialRatio(
            long availableAgents,
            double contactRate,
            double aggressiveness,
            double abandonmentRate,
            long callsInProgress
    ) {
        if (availableAgents == 0) {
            return 0;
        }

        // Ensure contact rate is valid
        if (contactRate <= 0) {
            contactRate = 0.40; // Default 40%
        }

        // Calculate base ratio
        double ratioBase = availableAgents / contactRate;

        // Apply aggressiveness factor
        double ratio = ratioBase * aggressiveness;

        // Adjust if abandonment rate is too high (> 5%)
        if (abandonmentRate > 0.05) {
            logger.warn("Abandonment rate too high: {}%, reducing dial ratio", abandonmentRate * 100);
            ratio = ratio * 0.8; // Reduce by 20%
        }

        // Limit maximum ratio (no more than 3x available agents)
        ratio = Math.min(ratio, availableAgents * 3);

        // Calculate calls to make (ratio minus calls already in progress)
        int callsToMake = (int) Math.max(0, ratio - callsInProgress);

        logger.debug("Dial ratio calculation: availableAgents={}, contactRate={}, aggressiveness={}, " +
                        "abandonmentRate={}, callsInProgress={}, ratio={}, callsToMake={}",
                availableAgents, contactRate, aggressiveness, abandonmentRate, callsInProgress, ratio, callsToMake);

        return callsToMake;
    }

    /**
     * Calculate current calls in progress for a campaign
     */
    public long getCallsInProgress(Long campaignId) {
        return callRepository.countInProgressCallsByCampaign(campaignId);
    }
}
