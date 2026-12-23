package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Body of POST /api/listings. {@code ownerId} must name an existing profile (404 otherwise).
 * {@code tags} may be omitted (treated as no tags).
 */
public record RepairRequestCreateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags,
        @NotNull @Positive Long ownerId) {
}
