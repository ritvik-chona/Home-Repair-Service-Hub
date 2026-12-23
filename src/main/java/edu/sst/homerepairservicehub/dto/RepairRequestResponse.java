package edu.sst.homerepairservicehub.dto;

import java.util.List;

/** What the API returns for a listing. The owner is exposed by id only. */
public record RepairRequestResponse(
        Long id,
        String title,
        String description,
        List<String> tags,
        Long ownerId) {
}
