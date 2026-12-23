package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Body of PATCH /api/listings/{id}. Every field is optional.
 * An omitted field and an explicit JSON null both mean "leave unchanged".
 * A supplied value must still be valid; send [] to clear the tags.
 */
public record RepairRequestPatchRequest(
        @Pattern(regexp = ValidationPatterns.NOT_BLANK, message = "must not be blank") @Size(max = 150) String title,
        @Pattern(regexp = ValidationPatterns.NOT_BLANK, message = "must not be blank") @Size(max = 2000) String description,
        @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags,
        @Positive Long ownerId) {
}
