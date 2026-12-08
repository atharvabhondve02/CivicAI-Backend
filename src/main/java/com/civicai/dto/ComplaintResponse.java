
package com.civicai.dto;

import com.civicai.entity.Complaint;

import java.time.LocalDateTime;
import java.time.Duration;

public class ComplaintResponse {

    private Long id;
    private String category;
    private String description;
    private String location;
    private Double latitude;
    private Double longitude;
    private String imagePath;
    private String department;
    private String status;
    private Double aiConfidence;
    private LocalDateTime createdAt;

    // Duplicate complaint information
    private Integer reportCount;
    private Long duplicateOfId;
    private Long masterComplaintId;
    private boolean duplicate;

    // Escalation information
    private Boolean escalated;
    private LocalDateTime escalatedAt;
    private Integer escalationLevel;
    private Long pendingHours;
    private Long pendingDays;

    // Priority assessment information
    private Integer severityScore;
    private Double affectedAreaPercentage;
    private Double priorityScore;
    private String priorityLevel;

    public ComplaintResponse(Complaint complaint) {

        this.id = complaint.getId();
        this.category = complaint.getCategory();
        this.description = complaint.getDescription();
        this.location = complaint.getLocation();
        this.latitude = complaint.getLatitude();
        this.longitude = complaint.getLongitude();
        this.imagePath = complaint.getImagePath();
        this.department = complaint.getDepartment();
        this.status = complaint.getStatus();
        this.aiConfidence = complaint.getAiConfidence();
        this.createdAt = complaint.getCreatedAt();

        // Duplicate information
        this.duplicate = complaint.getDuplicateOf() != null;

        if (this.duplicate) {
            Complaint master = complaint.getDuplicateOf();

            this.duplicateOfId = master.getId();
            this.masterComplaintId = master.getId();
            this.reportCount = master.getReportCount();
        } else {
            this.duplicateOfId = null;
            this.masterComplaintId = complaint.getId();
            this.reportCount = complaint.getReportCount();
        }

        // Escalation information
        this.escalated = complaint.getEscalated();
        this.escalatedAt = complaint.getEscalatedAt();
        this.escalationLevel = complaint.getEscalationLevel();

        // Pending duration
        if (complaint.getCreatedAt() != null) {

            boolean active =
                    "SUBMITTED".equals(complaint.getStatus()) ||
                            "IN_PROGRESS".equals(complaint.getStatus());

            LocalDateTime endTime = active
                    ? LocalDateTime.now()
                    : complaint.getCreatedAt();

            Duration duration = Duration.between(
                    complaint.getCreatedAt(),
                    endTime
            );

            this.pendingHours = duration.toHours();
            this.pendingDays = duration.toDays();

        } else {
            this.pendingHours = 0L;
            this.pendingDays = 0L;
        }

        // Priority assessment information
        this.severityScore = complaint.getSeverityScore();
        this.affectedAreaPercentage =
                complaint.getAffectedAreaPercentage();
        this.priorityScore = complaint.getPriorityScore();
        this.priorityLevel = complaint.getPriorityLevel();
    }

    public Long getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getImagePath() {
        return imagePath;
    }

    public String getDepartment() {
        return department;
    }

    public String getStatus() {
        return status;
    }

    public Double getAiConfidence() {
        return aiConfidence;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Integer getReportCount() {
        return reportCount;
    }

    public Long getDuplicateOfId() {
        return duplicateOfId;
    }

    public Long getMasterComplaintId() {
        return masterComplaintId;
    }

    public boolean isDuplicate() {
        return duplicate;
    }

    public Boolean getEscalated() {
        return escalated;
    }

    public LocalDateTime getEscalatedAt() {
        return escalatedAt;
    }

    public Integer getEscalationLevel() {
        return escalationLevel;
    }

    public Long getPendingHours() {
        return pendingHours;
    }

    public Long getPendingDays() {
        return pendingDays;
    }

    // Priority getters
    public Integer getSeverityScore() {
        return severityScore;
    }

    public Double getAffectedAreaPercentage() {
        return affectedAreaPercentage;
    }

    public Double getPriorityScore() {
        return priorityScore;
    }

    public String getPriorityLevel() {
        return priorityLevel;
    }
}
