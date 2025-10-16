package com.callcenter.service;

import com.callcenter.dto.ContactDTO;
import com.callcenter.dto.ImportResult;
import com.callcenter.model.Contact;
import com.callcenter.repository.ContactRepository;
import com.callcenter.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ContactService {

    private static final Logger logger = LoggerFactory.getLogger(ContactService.class);

    @Autowired
    private ContactRepository contactRepository;

    public List<Contact> getAllContacts() {
        return contactRepository.findAll();
    }

    public Page<Contact> getAllContacts(Pageable pageable) {
        return contactRepository.findAll(pageable);
    }

    public Contact getContactById(Long id) {
        return contactRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found with id: " + id));
    }

    public List<Contact> getContactsByCampaign(Long campaignId) {
        return contactRepository.findByCampaign_Id(campaignId);
    }

    public Page<Contact> getContactsByCampaign(Long campaignId, Pageable pageable) {
        return contactRepository.findByCampaign_Id(campaignId, pageable);
    }

    public Page<Contact> searchContacts(Long campaignId, String searchTerm, Pageable pageable) {
        return contactRepository.searchContacts(campaignId, searchTerm, pageable);
    }

    @Transactional
    public Contact createContact(Contact contact) {
        logger.info("Creating contact: {} {} - {}", contact.getFirstName(), contact.getLastName(), contact.getPhoneNumber());
        contact.setStatus(Contact.ContactStatus.PENDING);
        contact.setAttempts(0);
        return contactRepository.save(contact);
    }

    @Transactional
    public Contact updateContact(Long id, Contact contactDetails) {
        logger.info("Updating contact: {}", id);
        Contact contact = getContactById(id);

        contact.setFirstName(contactDetails.getFirstName());
        contact.setLastName(contactDetails.getLastName());
        contact.setPhoneNumber(contactDetails.getPhoneNumber());
        contact.setEmail(contactDetails.getEmail());
        contact.setStatus(contactDetails.getStatus());
        contact.setNotes(contactDetails.getNotes());
        contact.setScheduleCallback(contactDetails.getScheduleCallback());
        contact.setTimeZone(contactDetails.getTimeZone());

        return contactRepository.save(contact);
    }

    @Transactional
    public void deleteContact(Long id) {
        logger.info("Deleting contact: {}", id);
        Contact contact = getContactById(id);
        contactRepository.delete(contact);
    }

    @Transactional
    public ImportResult importContactsFromCSV(Long campaignId, MultipartFile file) {
        logger.info("Importing contacts from CSV for campaign: {}", campaignId);

        ImportResult result = new ImportResult(0, 0, 0);
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            int lineNumber = 0;
            boolean isHeader = true;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                // Skip header
                if (isHeader) {
                    isHeader = false;
                    continue;
                }

                // Skip empty lines
                if (line.trim().isEmpty()) {
                    continue;
                }

                result.setTotalRecords(result.getTotalRecords() + 1);

                try {
                    String[] fields = line.split(",");

                    if (fields.length < 3) {
                        errors.add("Line " + lineNumber + ": Insufficient fields");
                        result.setFailedImports(result.getFailedImports() + 1);
                        continue;
                    }

                    // Parse CSV fields: firstName, lastName, phoneNumber, email, timeZone
                    String firstName = fields.length > 0 ? fields[0].trim() : "";
                    String lastName = fields.length > 1 ? fields[1].trim() : "";
                    String phoneNumber = fields.length > 2 ? fields[2].trim() : "";
                    String email = fields.length > 3 ? fields[3].trim() : "";
                    String timeZone = fields.length > 4 ? fields[4].trim() : "";

                    // Validate required fields
                    if (phoneNumber.isEmpty()) {
                        errors.add("Line " + lineNumber + ": Phone number is required");
                        result.setFailedImports(result.getFailedImports() + 1);
                        continue;
                    }

                    // Validate phone number format (basic validation)
                    if (!isValidPhoneNumber(phoneNumber)) {
                        errors.add("Line " + lineNumber + ": Invalid phone number format: " + phoneNumber);
                        result.setFailedImports(result.getFailedImports() + 1);
                        continue;
                    }

                    // Create contact
                    Contact contact = new Contact();
                    contact.setCampaignId(campaignId);
                    contact.setFirstName(firstName);
                    contact.setLastName(lastName);
                    contact.setPhoneNumber(phoneNumber);
                    contact.setEmail(email.isEmpty() ? null : email);
                    contact.setTimeZone(timeZone.isEmpty() ? null : timeZone);
                    contact.setStatus(Contact.ContactStatus.PENDING);
                    contact.setAttempts(0);

                    contactRepository.save(contact);
                    result.setSuccessfulImports(result.getSuccessfulImports() + 1);

                } catch (Exception e) {
                    errors.add("Line " + lineNumber + ": " + e.getMessage());
                    result.setFailedImports(result.getFailedImports() + 1);
                    logger.error("Error importing line {}", lineNumber, e);
                }
            }

            result.setErrors(errors);
            result.setMessage(String.format("Import completed: %d successful, %d failed out of %d total records",
                    result.getSuccessfulImports(), result.getFailedImports(), result.getTotalRecords()));

            logger.info("CSV import completed: {} successful, {} failed",
                    result.getSuccessfulImports(), result.getFailedImports());

        } catch (Exception e) {
            logger.error("Error importing CSV file", e);
            result.setMessage("Error importing CSV: " + e.getMessage());
        }

        return result;
    }

    private boolean isValidPhoneNumber(String phoneNumber) {
        // Remove common separators
        String cleaned = phoneNumber.replaceAll("[\\s\\-\\(\\)]", "");

        // Check if it contains only digits and optional + at start
        if (cleaned.matches("^\\+?[0-9]{7,15}$")) {
            return true;
        }

        return false;
    }

    @Transactional
    public Contact updateContactStatus(Long contactId, Contact.ContactStatus status, String notes) {
        Contact contact = getContactById(contactId);
        contact.setStatus(status);
        if (notes != null) {
            contact.setNotes(notes);
        }
        contact.setLastCallDate(LocalDateTime.now());
        return contactRepository.save(contact);
    }

    @Transactional
    public void incrementContactAttempts(Long contactId) {
        Contact contact = getContactById(contactId);
        contact.setAttempts(contact.getAttempts() + 1);
        contact.setLastCallDate(LocalDateTime.now());
        contactRepository.save(contact);
    }

    public Contact getNextPendingContact(Long campaignId, Integer maxAttempts) {
        List<Contact> contacts = contactRepository.findReadyToCallContacts(
                campaignId,
                maxAttempts,
                LocalDateTime.now(),
                Pageable.ofSize(1)
        );

        return contacts.isEmpty() ? null : contacts.get(0);
    }

    public List<Contact> getPendingContacts(Long campaignId, Integer maxAttempts, int limit) {
        return contactRepository.findReadyToCallContacts(
                campaignId,
                maxAttempts,
                LocalDateTime.now(),
                Pageable.ofSize(limit)
        );
    }
}
