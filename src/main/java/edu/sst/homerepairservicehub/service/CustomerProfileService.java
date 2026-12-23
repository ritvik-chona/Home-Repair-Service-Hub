package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CustomerProfileService {

    private final CustomerProfileRepository profileRepository;

    public CustomerProfileService(CustomerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, null);
        CustomerProfile profile = new CustomerProfile(
                request.name().trim(),
                email,
                request.description().trim(),
                TagNormalizer.normalize(request.tags()));
        return toResponse(saveAndFlush(profile));
    }

    public List<CustomerProfileResponse> findAll() {
        return profileRepository.findAll().stream().map(this::toResponse).toList();
    }

    public CustomerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    /** PUT: overwrites every editable field; the generated id is kept. */
    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, id);
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setTags(TagNormalizer.normalize(request.tags()));
        return toResponse(saveAndFlush(profile));
    }

    /** PATCH: only non-null fields are applied; null (omitted or explicit) leaves the field unchanged. */
    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getProfile(id);
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            profile.setTags(TagNormalizer.normalize(request.tags()));
        }
        return toResponse(saveAndFlush(profile));
    }

    public List<CustomerProfileResponse> searchByTag(String tag) {
        return profileRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private CustomerProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Customer profile " + id + " not found"));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict(email);
                });
    }

    /** The unique constraint is the final guard if two requests race for the same email. */
    private CustomerProfile saveAndFlush(CustomerProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw emailConflict(profile.getEmail());
        }
    }

    private static ResponseStatusException emailConflict(String email) {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "Contact email " + email + " is already used by another profile");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                TagNormalizer.sorted(profile.getTags()));
    }
}
