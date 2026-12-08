
package com.civicai.controller;

import com.civicai.dto.ComplaintResponse;
import com.civicai.entity.Complaint;
import com.civicai.entity.User;
import com.civicai.repository.ComplaintRepository;
import com.civicai.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final ComplaintRepository complaintRepository;

    @Value("${civicai.escalation.warning-hours:24}")
    private long warningHours;

    @Value("${civicai.escalation.overdue-hours:48}")
    private long overdueHours;

    @Value("${civicai.escalation.critical-hours:72}")
    private long criticalHours;

    public AdminController(
            UserRepository userRepository,
            ComplaintRepository complaintRepository) {

        this.userRepository = userRepository;
        this.complaintRepository = complaintRepository;
    }

    // ADMIN DASHBOARD STATISTICS
    @GetMapping("/dashboard/stats")
    public Map<String, Object> getDashboardStats() {

        Map<String, Object> stats = new LinkedHashMap<>();

        stats.put("totalCitizens",
                userRepository.countByRole("CITIZEN"));

        stats.put("totalOfficers",
                userRepository.countByRole("OFFICER"));

        List<Complaint> mainComplaints =
                complaintRepository.findByDuplicateOfIsNull();

        stats.put("totalComplaints", mainComplaints.size());

        stats.put("pendingComplaints",
                mainComplaints.stream()
                        .filter(c -> "SUBMITTED".equals(c.getStatus()))
                        .count());

        stats.put("inProgressComplaints",
                mainComplaints.stream()
                        .filter(c -> "IN_PROGRESS".equals(c.getStatus()))
                        .count());

        stats.put("resolvedComplaints",
                mainComplaints.stream()
                        .filter(c -> "RESOLVED".equals(c.getStatus()))
                        .count());

        // Total citizen reports, including duplicates
        stats.put("totalCitizenReports",
                complaintRepository.count());

        // ESCALATION STATISTICS
        long warningCount = 0;
        long overdueCount = 0;
        long criticalCount = 0;
        long escalatedCount = 0;

        for (Complaint complaint : mainComplaints) {

            boolean active =
                    "SUBMITTED".equals(complaint.getStatus()) ||
                            "IN_PROGRESS".equals(complaint.getStatus());

            if (!active || complaint.getCreatedAt() == null) {
                continue;
            }

            long pendingHours = Duration.between(
                    complaint.getCreatedAt(),
                    LocalDateTime.now()
            ).toHours();

            if (pendingHours >= criticalHours) {
                criticalCount++;
            } else if (pendingHours >= overdueHours) {
                overdueCount++;
            } else if (pendingHours >= warningHours) {
                warningCount++;
            }

            if (Boolean.TRUE.equals(complaint.getEscalated())) {
                escalatedCount++;
            }
        }

        stats.put("warningComplaints", warningCount);
        stats.put("overdueComplaints", overdueCount);
        stats.put("criticalComplaints", criticalCount);
        stats.put("escalatedComplaints", escalatedCount);

        return stats;
    }

    // MAIN COMPLAINTS WITH DUPLICATE REPORT COUNTS
    @GetMapping("/complaints")
    public List<ComplaintResponse> getAllComplaints() {

        List<Complaint> complaints =
                complaintRepository.findByDuplicateOfIsNull();

        List<ComplaintResponse> responses =
                new ArrayList<>();

        for (Complaint complaint : complaints) {
            responses.add(new ComplaintResponse(complaint));
        }

        return responses;
    }

    // DEPARTMENT-WISE MAIN COMPLAINT STATISTICS
    @GetMapping("/departments")
    public Map<String, Long> getDepartmentStats() {

        Map<String, Long> departments =
                new LinkedHashMap<>();

        List<Complaint> mainComplaints =
                complaintRepository.findByDuplicateOfIsNull();

        departments.put("Sanitation Department",
                countByDepartment(mainComplaints, "Sanitation Department"));

        departments.put("Road Department",
                countByDepartment(mainComplaints, "Road Department"));

        departments.put("Electrical Department",
                countByDepartment(mainComplaints, "Electrical Department"));

        departments.put("Water Supply Department",
                countByDepartment(mainComplaints, "Water Supply Department"));

        departments.put("Drainage Department",
                countByDepartment(mainComplaints, "Drainage Department"));

        departments.put("Central Review",
                countByDepartment(mainComplaints, "Central Review"));

        return departments;
    }

    private long countByDepartment(
            List<Complaint> complaints,
            String department) {

        return complaints.stream()
                .filter(c -> department.equals(c.getDepartment()))
                .count();
    }

    // OVERALL AND DEPARTMENT-WISE PRIORITY STATISTICS
    @GetMapping("/priority-stats")
    public Map<String, Object> getPriorityStats() {

        List<Complaint> mainComplaints =
                complaintRepository.findByDuplicateOfIsNull();

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put("totalComplaints", mainComplaints.size());

        result.put("critical",
                countByPriority(mainComplaints, "CRITICAL"));

        result.put("high",
                countByPriority(mainComplaints, "HIGH"));

        result.put("medium",
                countByPriority(mainComplaints, "MEDIUM"));

        result.put("low",
                countByPriority(mainComplaints, "LOW"));

        Map<String, Object> departmentStats =
                new LinkedHashMap<>();

        String[] departmentNames = {
                "Sanitation Department",
                "Road Department",
                "Electrical Department",
                "Water Supply Department",
                "Drainage Department",
                "Central Review"
        };

        for (String department : departmentNames) {

            List<Complaint> departmentComplaints =
                    mainComplaints.stream()
                            .filter(c -> department.equals(
                                    c.getDepartment()))
                            .toList();

            Map<String, Object> priorityCounts =
                    new LinkedHashMap<>();

            priorityCounts.put("total",
                    departmentComplaints.size());

            priorityCounts.put("critical",
                    countByPriority(departmentComplaints, "CRITICAL"));

            priorityCounts.put("high",
                    countByPriority(departmentComplaints, "HIGH"));

            priorityCounts.put("medium",
                    countByPriority(departmentComplaints, "MEDIUM"));

            priorityCounts.put("low",
                    countByPriority(departmentComplaints, "LOW"));

            departmentStats.put(department, priorityCounts);
        }

        result.put("departments", departmentStats);

        return result;
    }

    private long countByPriority(
            List<Complaint> complaints,
            String priority) {

        return complaints.stream()
                .filter(c -> priority.equals(c.getPriorityLevel()))
                .count();
    }

    // ALL OFFICERS
    @GetMapping("/officers")
    public List<Map<String, Object>> getAllOfficers() {

        List<User> officers =
                userRepository.findByRole("OFFICER");

        List<Map<String, Object>> responses =
                new ArrayList<>();

        for (User officer : officers) {

            Map<String, Object> data =
                    new LinkedHashMap<>();

            data.put("id", officer.getId());
            data.put("name", officer.getName());
            data.put("email", officer.getEmail());
            data.put("role", officer.getRole());

            responses.add(data);
        }

        return responses;
    }
}
