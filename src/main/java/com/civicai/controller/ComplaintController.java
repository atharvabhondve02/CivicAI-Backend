
package com.civicai.controller;

import com.civicai.dto.ComplaintResponse;
import com.civicai.entity.Complaint;
import com.civicai.service.ComplaintService;
import com.civicai.service.ImageStorageService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final ImageStorageService imageStorageService;

    public ComplaintController(
            ComplaintService complaintService,
            ImageStorageService imageStorageService) {

        this.complaintService = complaintService;
        this.imageStorageService = imageStorageService;
    }

    @PostMapping(
            value = "/submit",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ComplaintResponse> submitComplaint(
            Authentication authentication,
            @RequestParam String category,
            @RequestParam String description,
            @RequestParam String location,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) MultipartFile image,
            @RequestParam(required = false) Double aiConfidence)
            throws IOException {

        Complaint complaint = complaintService.submitComplaint(
                authentication.getName(),
                category,
                description,
                location,
                latitude,
                longitude,
                image,
                aiConfidence
        );

        return ResponseEntity.ok(new ComplaintResponse(complaint));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ComplaintResponse>> getMyComplaints(
            Authentication authentication) {

        List<ComplaintResponse> complaints =
                complaintService.getUserComplaints(
                                authentication.getName())
                        .stream()
                        .map(ComplaintResponse::new)
                        .toList();

        return ResponseEntity.ok(complaints);
    }

    @GetMapping("/officer/department")
    public ResponseEntity<Map<String, String>> getOfficerDepartment(
            Authentication authentication) {

        String department = complaintService.getOfficer(
                authentication.getName()).getDepartment();

        return ResponseEntity.ok(
                Map.of("department", department)
        );
    }

    @GetMapping("/officer")
    public ResponseEntity<List<ComplaintResponse>> getOfficerComplaints(
            Authentication authentication) {

        List<ComplaintResponse> complaints =
                complaintService.getDepartmentComplaints(
                                authentication.getName())
                        .stream()
                        .map(ComplaintResponse::new)
                        .toList();

        return ResponseEntity.ok(complaints);
    }

    @PutMapping("/officer/{id}/priority-assessment")
    public ResponseEntity<ComplaintResponse> assessComplaintPriority(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {

        Object severityValue = request.get("severityScore");
        Object areaValue = request.get("affectedAreaPercentage");

        if (!(severityValue instanceof Number) ||
                !(areaValue instanceof Number)) {

            throw new IllegalArgumentException(
                    "severityScore and affectedAreaPercentage are required");
        }

        Integer severityScore =
                ((Number) severityValue).intValue();

        Double affectedAreaPercentage =
                ((Number) areaValue).doubleValue();

        Complaint complaint =
                complaintService.assessComplaintPriority(
                        authentication.getName(),
                        id,
                        severityScore,
                        affectedAreaPercentage
                );

        return ResponseEntity.ok(new ComplaintResponse(complaint));
    }

    // Citizen, assigned officer or admin retrieves complaint image.
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getComplaintImage(
            Authentication authentication,
            @PathVariable Long id) throws IOException {

        Complaint complaint = complaintService.getComplaintForImage(
                authentication.getName(), id);

        if (complaint.getImagePath() == null ||
                complaint.getImagePath().isBlank()) {

            return ResponseEntity.notFound().build();
        }

        return loadImage(
                complaint.getImagePath(),
                "complaint-image"
        );
    }

    // Officer uploads resolution proof.
    @PostMapping(
            value = "/officer/{id}/resolve",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ComplaintResponse> resolveComplaintWithProof(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam("image") MultipartFile image)
            throws IOException {

        Complaint complaint =
                complaintService.resolveComplaintWithProof(
                        authentication.getName(),
                        id,
                        image
                );

        return ResponseEntity.ok(new ComplaintResponse(complaint));
    }

    // Citizen, assigned officer or admin retrieves resolution proof.
    @GetMapping("/{id}/resolution-image")
    public ResponseEntity<byte[]> getResolutionImage(
            Authentication authentication,
            @PathVariable Long id) throws IOException {

        Complaint complaint = complaintService.getComplaintForImage(
                authentication.getName(), id);

        if (complaint.getResolutionImagePath() == null ||
                complaint.getResolutionImagePath().isBlank()) {

            return ResponseEntity.notFound().build();
        }

        return loadImage(
                complaint.getResolutionImagePath(),
                "resolution-proof"
        );
    }

    @PutMapping("/officer/{id}/status")
    public ResponseEntity<ComplaintResponse> updateComplaintStatus(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        Complaint complaint =
                complaintService.updateComplaintStatus(
                        authentication.getName(),
                        id,
                        request.get("status")
                );

        return ResponseEntity.ok(new ComplaintResponse(complaint));
    }

    // Common method for local and Cloudinary images.
    private ResponseEntity<byte[]> loadImage(
            String imageReference,
            String downloadName) throws IOException {

        try {

            ImageStorageService.ImageContent content =
                    imageStorageService.loadImage(imageReference);

            return ResponseEntity.ok()
                    .contentType(
                            MediaType.parseMediaType(content.contentType())
                    )
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + downloadName + "\""
                    )
                    .body(content.bytes());

        } catch (NoSuchFileException exception) {

            return ResponseEntity.notFound().build();
        }
    }
}
