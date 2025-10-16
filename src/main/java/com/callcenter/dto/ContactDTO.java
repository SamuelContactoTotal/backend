package com.callcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContactDTO {

    private Long id;

    @NotNull(message = "Campaign ID is required")
    private Long campaignId;

    private String firstName;

    private String lastName;

    @NotBlank(message = "Phone number is required")
    private String phoneNumber;

    @Email(message = "Invalid email format")
    private String email;

    private String status;

    private LocalDateTime lastCallDate;

    private Integer attempts;

    private String notes;

    private LocalDateTime scheduleCallback;

    private String timeZone;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Additional fields for display
    private String fullName;
    private String campaignName;
}
