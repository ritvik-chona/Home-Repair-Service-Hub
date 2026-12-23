package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Body of PATCH /api/profiles/{id}. Every field is optional.
 * An omitted field and an explicit JSON null both mean "leave unchanged".
 * A supplied value must still be valid (no blank strings); send [] to clear the tags.
 */
public record CustomerProfilePatchRequest(
        @Pattern(regexp = ValidationPatterns.NOT_BLANK, message = "must not be blank") @Size(max = 100) String name,
        @Email @Pattern(regexp = ValidationPatterns.NOT_BLANK, message = "must not be blank") @Size(max = 254) String email,
        @Pattern(regexp = ValidationPatterns.NOT_BLANK, message = "must not be blank") @Size(max = 1000) String description,
        @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags) {
}
