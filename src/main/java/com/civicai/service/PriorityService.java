
package com.civicai.service;

import com.civicai.entity.Complaint;
import com.civicai.repository.ComplaintRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.List;

@Service
public class PriorityService {

    private final ComplaintRepository complaintRepository;

    public PriorityService(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    public void calculatePriority(Complaint complaint) {

        int severity = complaint.getSeverityScore() != null
                ? complaint.getSeverityScore() : 1;

        severity = Math.max(1, Math.min(5, severity));

        double severityPoints = ((severity - 1) / 4.0) * 100.0;

        double affectedArea =
                complaint.getAffectedAreaPercentage() != null
                        ? complaint.getAffectedAreaPercentage() : 0.0;

        affectedArea = Math.max(0.0, Math.min(100.0, affectedArea));

        double areaPoints = affectedArea;

        int reportCount = complaint.getReportCount() != null
                ? complaint.getReportCount() : 1;

        reportCount = Math.max(1, reportCount);

        double reportPoints = Math.min(reportCount * 10.0, 100.0);

        LocalDateTime createdAt = complaint.getCreatedAt();

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        long waitingHours = Math.max(
                0,
                Duration.between(
                        createdAt,
                        LocalDateTime.now()
                ).toHours()
        );

        double waitingPoints = Math.min(
                (waitingHours / 72.0) * 100.0,
                100.0
        );

        double finalScore =
                (severityPoints * 0.35) +
                        (areaPoints * 0.30) +
                        (reportPoints * 0.20) +
                        (waitingPoints * 0.15);

        finalScore = Math.round(finalScore * 100.0) / 100.0;

        complaint.setPriorityScore(finalScore);

        if (finalScore >= 85) {
            complaint.setPriorityLevel("CRITICAL");
        } else if (finalScore >= 70) {
            complaint.setPriorityLevel("HIGH");
        } else if (finalScore >= 40) {
            complaint.setPriorityLevel("MEDIUM");
        } else {
            complaint.setPriorityLevel("LOW");
        }
    }

    // Recalculate priorities for all main complaints every hour
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void recalculateActiveComplaintPriorities() {

        List<Complaint> complaints =
                complaintRepository.findByDuplicateOfIsNull();

        for (Complaint complaint : complaints) {

            calculatePriority(complaint);
            complaintRepository.save(complaint);
        }
    }
}
