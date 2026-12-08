
package com.civicai.service;

import com.civicai.entity.Complaint;
import com.civicai.repository.ComplaintRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ComplaintEscalationService {

    @Value("${civicai.escalation.warning-hours:24}")
    private long warningHours;

    @Value("${civicai.escalation.overdue-hours:48}")
    private long overdueHours;

    @Value("${civicai.escalation.critical-hours:72}")
    private long criticalHours;

    private final ComplaintRepository complaintRepository;

    public ComplaintEscalationService(
            ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    @Scheduled(fixedRate = 300000)
    @Transactional
    public void checkOverdueComplaints() {

        LocalDateTime now = LocalDateTime.now();

        List<Complaint> complaints =
                complaintRepository.findByDuplicateOfIsNull();

        for (Complaint complaint : complaints) {

            if (complaint.getCreatedAt() == null) {
                continue;
            }

            boolean active =
                    "SUBMITTED".equals(complaint.getStatus()) ||
                            "IN_PROGRESS".equals(complaint.getStatus());

            if (!active) {
                continue;
            }

            long pendingHours = Duration.between(
                    complaint.getCreatedAt(),
                    now
            ).toHours();

            int level = 0;

            if (pendingHours >= criticalHours) {
                level = 3;
            } else if (pendingHours >= overdueHours) {
                level = 2;
            } else if (pendingHours >= warningHours) {
                level = 1;
            }

            if (level > 0) {

                complaint.setEscalated(true);

                if (complaint.getEscalatedAt() == null) {
                    complaint.setEscalatedAt(now);
                }

                complaint.setEscalationLevel(level);

                complaintRepository.save(complaint);
            }
        }
    }
}
