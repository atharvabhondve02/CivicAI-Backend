
package com.civicai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String category;

    @Column(length = 2000)
    private String description;

    // Original complaint photo
    private String imagePath;

    // Officer's after-resolution photo
    @Column(name = "resolution_image_path")
    private String resolutionImagePath;

    // Resolution timestamp
    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    private String location;

    private Double latitude;

    private Double longitude;

    private String department;

    @Column(nullable = false)
    private String status = "SUBMITTED";

    private LocalDateTime createdAt;

    // Duplicate complaint tracking
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "duplicate_of_id")
    private Complaint duplicateOf;

    @Column(name = "report_count", nullable = false)
    private Integer reportCount = 1;

    // Escalation tracking
    @Column(name = "escalated", nullable = false)
    private Boolean escalated = false;

    @Column(name = "escalated_at")
    private LocalDateTime escalatedAt;

    @Column(name = "escalation_level")
    private Integer escalationLevel = 0;

    // Smart Priority Management

    @Column(name = "severity_score")
    private Integer severityScore = 1;

    @Column(name = "affected_area_percentage")
    private Double affectedAreaPercentage = 0.0;

    @Column(name = "priority_score")
    private Double priorityScore = 0.0;

    @Column(name = "priority_level")
    private String priorityLevel = "LOW";

    public Complaint() {
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (reportCount == null) {
            reportCount = 1;
        }

        if (escalated == null) {
            escalated = false;
        }

        if (escalationLevel == null) {
            escalationLevel = 0;
        }

        if (severityScore == null) {
            severityScore = 1;
        }

        if (affectedAreaPercentage == null) {
            affectedAreaPercentage = 0.0;
        }

        if (priorityScore == null) {
            priorityScore = 0.0;
        }

        if (priorityLevel == null) {
            priorityLevel = "LOW";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getResolutionImagePath() {
        return resolutionImagePath;
    }

    public void setResolutionImagePath(String resolutionImagePath) {
        this.resolutionImagePath = resolutionImagePath;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public Double getAiConfidence() {
        return aiConfidence;
    }

    public void setAiConfidence(Double aiConfidence) {
        this.aiConfidence = aiConfidence;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Complaint getDuplicateOf() {
        return duplicateOf;
    }

    public void setDuplicateOf(Complaint duplicateOf) {
        this.duplicateOf = duplicateOf;
    }

    public Integer getReportCount() {
        return reportCount;
    }

    public void setReportCount(Integer reportCount) {
        this.reportCount = reportCount;
    }

    public Boolean getEscalated() {
        return escalated;
    }

    public void setEscalated(Boolean escalated) {
        this.escalated = escalated;
    }

    public LocalDateTime getEscalatedAt() {
        return escalatedAt;
    }

    public void setEscalatedAt(LocalDateTime escalatedAt) {
        this.escalatedAt = escalatedAt;
    }

    public Integer getEscalationLevel() {
        return escalationLevel;
    }

    public void setEscalationLevel(Integer escalationLevel) {
        this.escalationLevel = escalationLevel;
    }

    // Priority getters and setters

    public Integer getSeverityScore() {
        return severityScore;
    }

    public void setSeverityScore(Integer severityScore) {
        this.severityScore = severityScore;
    }

    public Double getAffectedAreaPercentage() {
        return affectedAreaPercentage;
    }

    public void setAffectedAreaPercentage(Double affectedAreaPercentage) {
        this.affectedAreaPercentage = affectedAreaPercentage;
    }

    public Double getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(Double priorityScore) {
        this.priorityScore = priorityScore;
    }

    public String getPriorityLevel() {
        return priorityLevel;
    }

    public void setPriorityLevel(String priorityLevel) {
        this.priorityLevel = priorityLevel;
    }
}
