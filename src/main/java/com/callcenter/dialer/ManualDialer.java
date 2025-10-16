package com.callcenter.dialer;

import com.callcenter.model.Contact;
import com.callcenter.service.ContactService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Manual Dialer
 *
 * In manual mode, the agent requests the next contact and manually initiates the call.
 * The system provides the contact information, and the agent decides when to call.
 */
@Component
public class ManualDialer {

    private static final Logger logger = LoggerFactory.getLogger(ManualDialer.class);

    @Autowired
    private ContactService contactService;

    /**
     * Get the next contact for a manual call
     */
    public Contact getNextContact(Long campaignId, Integer maxAttempts) {
        logger.debug("Getting next contact for manual dialing in campaign: {}", campaignId);

        Contact contact = contactService.getNextPendingContact(campaignId, maxAttempts);

        if (contact != null) {
            logger.info("Next contact for manual dialing: {} {} - {}",
                    contact.getFirstName(), contact.getLastName(), contact.getPhoneNumber());
        } else {
            logger.info("No pending contacts available for campaign: {}", campaignId);
        }

        return contact;
    }

    /**
     * Skip a contact (mark it for later or exclude it)
     */
    public void skipContact(Long contactId, String reason) {
        logger.info("Skipping contact: {} - Reason: {}", contactId, reason);

        // Could implement logic to schedule for later or mark as skipped
        // For now, just log it
    }
}
