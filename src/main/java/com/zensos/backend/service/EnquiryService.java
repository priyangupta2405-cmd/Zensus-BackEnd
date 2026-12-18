package com.zensos.backend.service;

import com.zensos.backend.dto.ApiResponse;
import com.zensos.backend.dto.EnquiryRequest;
import com.zensos.backend.entity.Enquiry;
import com.zensos.backend.repository.EnquiryRepository;
import java.time.LocalDateTime;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnquiryService {

    static final Set<String> SERVICES = Set.of(
            "Help me choose",
            "Bronze — Monitor",
            "Silver — Manage",
            "Gold — Optimize & Secure",
            "Azure Assessment");

    private final EnquiryRepository enquiryRepository;

    public EnquiryService(EnquiryRepository enquiryRepository) {
        this.enquiryRepository = enquiryRepository;
    }

    @Transactional
    public ApiResponse create(EnquiryRequest request) {
        String service = request.getServiceOfInterest().trim();
        if (!SERVICES.contains(service)) {
            return ApiResponse.error("Choose a service from the list");
        }
        Enquiry enquiry = new Enquiry();
        enquiry.setFullName(request.getFullName().trim());
        enquiry.setCompany(blankToNull(request.getCompany()));
        enquiry.setEmail(request.getEmail().trim().toLowerCase());
        enquiry.setPhone(blankToNull(request.getPhone()));
        enquiry.setServiceOfInterest(service);
        enquiry.setMessage(blankToNull(request.getMessage()));
        enquiry.setSubmittedBy(blankToNull(request.getSubmittedBy()));
        enquiry.setCreatedAt(LocalDateTime.now());
        enquiryRepository.save(enquiry);
        return ApiResponse.ok("Your enquiry has been sent to the ZensusTech team");
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
