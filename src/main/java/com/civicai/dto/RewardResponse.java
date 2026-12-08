
package com.civicai.dto;

import com.civicai.entity.Reward;
import java.time.LocalDateTime;

public class RewardResponse {

    private Long id;
    private int points;
    private String reason;
    private LocalDateTime createdAt;

    public RewardResponse(Reward reward) {
        this.id = reward.getId();
        this.points = reward.getPoints();
        this.reason = reward.getReason();
        this.createdAt = reward.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public int getPoints() {
        return points;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
