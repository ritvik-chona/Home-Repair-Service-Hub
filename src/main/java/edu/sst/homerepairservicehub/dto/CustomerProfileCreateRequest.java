package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Body of POST /api/profiles. The id is generated, so the client never sends it.
 * {@code tags} may be omitted (treated as no tags).
 */
public record CustomerProfileCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 1000) String description,
        @Size(max = 20) Set<@NotBlank @Size(max = 50) String> tags) {
}
