
package com.civicai.service;

import com.civicai.entity.Complaint;
import com.civicai.entity.User;
import com.civicai.repository.ComplaintRepository;
import com.civicai.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final DepartmentService departmentService;
    private final ImageStorageService imageStorageService;
    private final NotificationService notificationService;
    private final RewardService rewardService;
    private final PriorityService priorityService;

    private static final double DUPLICATE_RADIUS_METERS = 30.0;

    public ComplaintService(
            ComplaintRepository complaintRepository,
            UserRepository userRepository,
            DepartmentService departmentService,
            ImageStorageService imageStorageService,
            NotificationService notificationService,
            RewardService rewardService,
            PriorityService priorityService) {

        this.complaintRepository = complaintRepository;
        this.userRepository = userRepository;
        this.departmentService = departmentService;
        this.imageStorageService = imageStorageService;
        this.notificationService = notificationService;
        this.rewardService = rewardService;
        this.priorityService = priorityService;
    }

    @Transactional
    public Complaint submitComplaint(
            String email,
            String category,
            String description,
            String location,
            Double latitude,
            Double longitude,
            MultipartFile image,
            Double aiConfidence) throws IOException {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String department = departmentService.assignDepartment(category);

        if (latitude != null && longitude != null) {

            List<Complaint> nearbyComplaints =
                    complaintRepository.findNearbyComplaints(
                            category,
                            latitude,
                            longitude,
                            DUPLICATE_RADIUS_METERS
                    );

            if (!nearbyComplaints.isEmpty()) {

                Complaint originalComplaint = nearbyComplaints.get(0);

                String imagePath = imageStorageService.storeImage(image);

                Complaint duplicateComplaint = new Complaint();

                duplicateComplaint.setUser(user);
                duplicateComplaint.setCategory(category);
                duplicateComplaint.setDescription(description);
                duplicateComplaint.setLocation(location);
                duplicateComplaint.setLatitude(latitude);
                duplicateComplaint.setLongitude(longitude);
                duplicateComplaint.setImagePath(imagePath);
                duplicateComplaint.setAiConfidence(aiConfidence);
                duplicateComplaint.setDepartment(department);
                duplicateComplaint.setStatus("SUBMITTED");
                duplicateComplaint.setDuplicateOf(originalComplaint);

                Complaint savedDuplicate =
                        complaintRepository.save(duplicateComplaint);

                long totalReports =
                        complaintRepository.countAllReportsForMaster(
                                originalComplaint.getId()
                        );

                originalComplaint.setReportCount(
                        Math.toIntExact(totalReports)
                );

                priorityService.calculatePriority(originalComplaint);

                complaintRepository.save(originalComplaint);

                notificationService.createNotification(
                        user,
                        savedDuplicate,
                        "Similar Complaint Found",
                        "Your report has been linked to existing complaint #" +
                                originalComplaint.getId() +
                                ". Total citizen reports for this issue: " +
                                totalReports + "."
                );

                return savedDuplicate;
            }
        }

        String imagePath = imageStorageService.storeImage(image);

        Complaint complaint = new Complaint();

        complaint.setUser(user);
        complaint.setCategory(category);
        complaint.setDescription(description);
        complaint.setLocation(location);
        complaint.setLatitude(latitude);
        complaint.setLongitude(longitude);
        complaint.setImagePath(imagePath);
        complaint.setAiConfidence(aiConfidence);
        complaint.setDepartment(department);
        complaint.setStatus("SUBMITTED");
        complaint.setReportCount(1);

        Complaint savedComplaint = complaintRepository.save(complaint);

        priorityService.calculatePriority(savedComplaint);

        savedComplaint = complaintRepository.save(savedComplaint);

        notificationService.createNotification(
                user,
                savedComplaint,
                "Complaint Submitted",
                "Your " + category +
                        " complaint has been submitted successfully. " +
                        "Assigned to " + department + "."
        );

        return savedComplaint;
    }

    public List<Complaint> getUserComplaints(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return complaintRepository.findByUser(user);
    }

    public User getOfficer(String email) {

        User officer = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Officer not found"));

        if (!"OFFICER".equals(officer.getRole())) {
            throw new RuntimeException("Officer access required");
        }

        if (officer.getDepartment() == null ||
                officer.getDepartment().isBlank()) {
            throw new RuntimeException("Officer department not assigned");
        }

        return officer;
    }

    @Transactional(readOnly = true)
    public List<Complaint> getDepartmentComplaints(String email) {

        User officer = getOfficer(email);

        return complaintRepository
                .findByDepartmentAndDuplicateOfIsNullOrderByPriorityScoreDescCreatedAtAsc(
                        officer.getDepartment()
                );
    }

    // Officer assesses complaint severity and affected area.
    @Transactional
    public Complaint assessComplaintPriority(
            String email,
            Long complaintId,
            Integer severityScore,
            Double affectedAreaPercentage) {

        User officer = getOfficer(email);

        if (severityScore == null ||
                severityScore < 1 ||
                severityScore > 5) {
            throw new IllegalArgumentException(
                    "Severity must be between 1 and 5");
        }

        if (affectedAreaPercentage == null ||
                affectedAreaPercentage < 0 ||
                affectedAreaPercentage > 100) {
            throw new IllegalArgumentException(
                    "Affected area must be between 0 and 100");
        }

        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() ->
                        new RuntimeException("Complaint not found"));

        if (!officer.getDepartment().equals(complaint.getDepartment())) {
            throw new RuntimeException(
                    "You cannot assess complaints from another department");
        }

        if (complaint.getDuplicateOf() != null) {
            throw new RuntimeException(
                    "Only the main complaint can be assessed");
        }

        if ("RESOLVED".equals(complaint.getStatus()) ||
                "REJECTED".equals(complaint.getStatus())) {
            throw new RuntimeException(
                    "Closed complaints cannot be reassessed");
        }

        complaint.setSeverityScore(severityScore);
        complaint.setAffectedAreaPercentage(affectedAreaPercentage);

        priorityService.calculatePriority(complaint);

        return complaintRepository.save(complaint);
    }

    public Complaint getComplaintForImage(
            String email,
            Long complaintId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new RuntimeException("Complaint not found"));

        if ("ADMIN".equals(user.getRole())) {
            return complaint;
        }

        if ("OFFICER".equals(user.getRole())) {

            if (user.getDepartment() == null ||
                    !user.getDepartment().equals(complaint.getDepartment())) {

                throw new RuntimeException(
                        "You cannot view this complaint image");
            }

            return complaint;
        }

        if (complaint.getUser().getId().equals(user.getId())) {
            return complaint;
        }

        throw new RuntimeException(
                "You cannot view this complaint image");
    }

    @Transactional
    public Complaint resolveComplaintWithProof(
            String email,
            Long complaintId,
            MultipartFile resolutionImage) throws IOException {

        User officer = getOfficer(email);

        if (resolutionImage == null || resolutionImage.isEmpty()) {
            throw new IllegalArgumentException(
                    "Resolution photo is required");
        }

        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new RuntimeException("Complaint not found"));

        if (!officer.getDepartment().equals(complaint.getDepartment())) {
            throw new RuntimeException(
                    "You cannot resolve complaints from another department");
        }

        if (complaint.getDuplicateOf() != null) {
            throw new RuntimeException(
                    "Duplicate reports cannot be resolved separately");
        }

        if ("RESOLVED".equals(complaint.getStatus())) {
            throw new RuntimeException("Complaint is already resolved");
        }

        if (!"IN_PROGRESS".equals(complaint.getStatus())) {
            throw new RuntimeException(
                    "Start work on the complaint before resolving it");
        }

        String resolutionImagePath =
                imageStorageService.storeImage(resolutionImage);

        complaint.setResolutionImagePath(resolutionImagePath);
        complaint.setResolvedAt(LocalDateTime.now());
        complaint.setStatus("RESOLVED");

        Complaint savedComplaint =
                complaintRepository.save(complaint);

        rewardService.awardComplaintResolution(savedComplaint);

        String title = "Complaint Resolved";

        String message = "The " +
                complaint.getCategory() +
                " issue you reported has been marked as resolved. " +
                "Resolution proof is now available.";

        notificationService.createNotification(
                complaint.getUser(),
                savedComplaint,
                title,
                message
        );

        List<Complaint> duplicateReports =
                complaintRepository.findByDuplicateOf(complaint);

        for (Complaint duplicate : duplicateReports) {

            duplicate.setStatus("RESOLVED");
            duplicate.setResolutionImagePath(resolutionImagePath);
            duplicate.setResolvedAt(savedComplaint.getResolvedAt());

            complaintRepository.save(duplicate);

            User reporter = duplicate.getUser();

            if (reporter != null &&
                    !reporter.getId().equals(complaint.getUser().getId())) {

                notificationService.createNotification(
                        reporter,
                        savedComplaint,
                        title,
                        message
                );
            }
        }

        return savedComplaint;
    }

    @Transactional
    public Complaint updateComplaintStatus(
            String email,
            Long complaintId,
            String newStatus) {

        User officer = getOfficer(email);

        if (newStatus == null ||
                !List.of(
                        "SUBMITTED",
                        "IN_PROGRESS",
                        "RESOLVED",
                        "REJECTED"
                ).contains(newStatus)) {

            throw new RuntimeException("Invalid complaint status");
        }

        if ("RESOLVED".equals(newStatus)) {
            throw new RuntimeException(
                    "Upload a resolution photo to resolve this complaint");
        }

        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new RuntimeException("Complaint not found"));

        if (!officer.getDepartment().equals(complaint.getDepartment())) {
            throw new RuntimeException(
                    "You cannot update complaints from another department");
        }

        if (complaint.getDuplicateOf() != null) {
            throw new RuntimeException(
                    "Duplicate reports cannot be processed as separate tasks");
        }

        String oldStatus = complaint.getStatus();

        complaint.setStatus(newStatus);

        Complaint savedComplaint =
                complaintRepository.save(complaint);

        if (!newStatus.equals(oldStatus)) {

            String title;
            String message;

            switch (newStatus) {

                case "IN_PROGRESS":
                    title = "Work Started";
                    message = "Work has started on your " +
                            complaint.getCategory() + " complaint.";
                    break;

                case "REJECTED":
                    title = "Complaint Rejected";
                    message = "The " +
                            complaint.getCategory() +
                            " complaint has been rejected.";
                    break;

                default:
                    title = "Complaint Status Updated";
                    message = "The complaint status is now " +
                            newStatus + ".";
                    break;
            }

            notificationService.createNotification(
                    complaint.getUser(),
                    savedComplaint,
                    title,
                    message
            );

            List<Complaint> duplicateReports =
                    complaintRepository.findByDuplicateOf(complaint);

            for (Complaint duplicate : duplicateReports) {

                duplicate.setStatus(newStatus);

                complaintRepository.save(duplicate);

                User reporter = duplicate.getUser();

                if (reporter != null &&
                        !reporter.getId().equals(
                                complaint.getUser().getId())) {

                    notificationService.createNotification(
                            reporter,
                            savedComplaint,
                            title,
                            message
                    );
                }
            }
        }

        return savedComplaint;
    }
}
