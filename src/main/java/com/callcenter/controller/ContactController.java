package com.callcenter.controller;

import com.callcenter.dto.ImportResult;
import com.callcenter.model.Contact;
import com.callcenter.service.ContactService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

    private static final Logger logger = LoggerFactory.getLogger(ContactController.class);

    @Autowired
    private ContactService contactService;

    @GetMapping
    public ResponseEntity<Page<Contact>> getAllContacts(Pageable pageable) {
        logger.debug("Getting all contacts with pagination");
        Page<Contact> contacts = contactService.getAllContacts(pageable);
        return ResponseEntity.ok(contacts);
    }

    @GetMapping("/list")
    public ResponseEntity<List<Contact>> getAllContactsList() {
        logger.debug("Getting all contacts list");
        List<Contact> contacts = contactService.getAllContacts();
        return ResponseEntity.ok(contacts);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Contact> getContactById(@PathVariable Long id) {
        logger.debug("Getting contact by id: {}", id);
        Contact contact = contactService.getContactById(id);
        return ResponseEntity.ok(contact);
    }

    @GetMapping("/campaign/{campaignId}")
    public ResponseEntity<Page<Contact>> getContactsByCampaign(
            @PathVariable Long campaignId,
            Pageable pageable) {
        logger.debug("Getting contacts for campaign: {}", campaignId);
        Page<Contact> contacts = contactService.getContactsByCampaign(campaignId, pageable);
        return ResponseEntity.ok(contacts);
    }

    @GetMapping("/campaign/{campaignId}/search")
    public ResponseEntity<Page<Contact>> searchContacts(
            @PathVariable Long campaignId,
            @RequestParam String searchTerm,
            Pageable pageable) {
        logger.debug("Searching contacts in campaign {} with term: {}", campaignId, searchTerm);
        Page<Contact> contacts = contactService.searchContacts(campaignId, searchTerm, pageable);
        return ResponseEntity.ok(contacts);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Contact> createContact(@Valid @RequestBody Contact contact) {
        logger.info("Creating new contact: {} {}", contact.getFirstName(), contact.getLastName());
        Contact createdContact = contactService.createContact(contact);
        return ResponseEntity.ok(createdContact);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Contact> updateContact(
            @PathVariable Long id,
            @Valid @RequestBody Contact contact) {
        logger.info("Updating contact: {}", id);
        Contact updatedContact = contactService.updateContact(id, contact);
        return ResponseEntity.ok(updatedContact);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<?> deleteContact(@PathVariable Long id) {
        logger.info("Deleting contact: {}", id);
        contactService.deleteContact(id);
        return ResponseEntity.ok().body("Contact deleted successfully");
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<ImportResult> importContacts(
            @RequestParam("campaignId") Long campaignId,
            @RequestParam("file") MultipartFile file) {
        logger.info("Importing contacts from CSV for campaign: {}", campaignId);

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    ImportResult.builder()
                            .message("File is empty")
                            .totalRecords(0)
                            .successfulImports(0)
                            .failedImports(0)
                            .build()
            );
        }

        ImportResult result = contactService.importContactsFromCSV(campaignId, file);
        return ResponseEntity.ok(result);
    }
}
