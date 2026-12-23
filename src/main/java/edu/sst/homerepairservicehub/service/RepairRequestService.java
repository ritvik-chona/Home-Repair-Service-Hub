package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RepairRequestService {

    private final RepairRequestRepository requestRepository;
    private final CustomerProfileRepository profileRepository;

    public RepairRequestService(RepairRequestRepository requestRepository,
                                CustomerProfileRepository profileRepository) {
        this.requestRepository = requestRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = getOwner(request.ownerId());
        RepairRequest listing = new RepairRequest(
                request.title().trim(),
                request.description().trim(),
                TagNormalizer.normalize(request.tags()),
                owner);
        return toResponse(requestRepository.save(listing));
    }

    public List<RepairRequestResponse> findAll() {
        return requestRepository.findAll().stream().map(this::toResponse).toList();
    }

    public RepairRequestResponse findById(Long id) {
        return toResponse(getListing(id));
    }

    /** PUT: overwrites every editable field, including the owner; the generated id is kept. */
    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest listing = getListing(id);
        CustomerProfile owner = getOwner(request.ownerId());
        listing.setTitle(request.title().trim());
        listing.setDescription(request.description().trim());
        listing.setTags(TagNormalizer.normalize(request.tags()));
        listing.setOwner(owner);
        return toResponse(requestRepository.save(listing));
    }

    /** PATCH: only non-null fields are applied; null (omitted or explicit) leaves the field unchanged. */
    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest listing = getListing(id);
        if (request.title() != null) {
            listing.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            listing.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            listing.setTags(TagNormalizer.normalize(request.tags()));
        }
        if (request.ownerId() != null) {
            listing.setOwner(getOwner(request.ownerId()));
        }
        return toResponse(requestRepository.save(listing));
    }

    public List<RepairRequestResponse> searchByTag(String tag) {
        return requestRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    /** Checks that the profile exists first, so an unknown owner is 404 rather than an empty list. */
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw ownerNotFound(ownerId);
        }
        return requestRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private RepairRequest getListing(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Repair request " + id + " not found"));
    }

    private CustomerProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId).orElseThrow(() -> ownerNotFound(ownerId));
    }

    private static ResponseStatusException ownerNotFound(Long ownerId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Owner profile " + ownerId + " not found");
    }

    private RepairRequestResponse toResponse(RepairRequest listing) {
        return new RepairRequestResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                TagNormalizer.sorted(listing.getTags()),
                listing.getOwner().getId());
    }
}
