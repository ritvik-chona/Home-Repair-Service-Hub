package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Body of PUT /api/profiles/{id}: the full editable state. Every field is required;
 * send an empty array to clear the tags. The id comes from the path and is preserved.
 */
public record CustomerProfileReplaceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 1000) String description,
        @NotNull @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags) {
}
