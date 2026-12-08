
package com.civicai.controller;

import com.civicai.dto.RewardResponse;
import com.civicai.entity.User;
import com.civicai.repository.UserRepository;
import com.civicai.service.RewardService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/rewards")
public class RewardController {

    private final RewardService rewardService;
    private final UserRepository userRepository;

    public RewardController(
            RewardService rewardService,
            UserRepository userRepository) {

        this.rewardService = rewardService;
        this.userRepository = userRepository;
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyRewards(
            Authentication authentication) {

        User user = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new RuntimeException("User not found"));

        if (!"CITIZEN".equalsIgnoreCase(user.getRole())) {
            return ResponseEntity.status(403)
                    .body("Rewards are only available to citizens");
        }

        long totalPoints =
                rewardService.getTotalPoints(user.getId());

        List<RewardResponse> history =
                rewardService.getRewardHistory(user.getId())
                        .stream()
                        .map(RewardResponse::new)
                        .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();

        response.put("totalPoints", totalPoints);
        response.put("history", history);

        return ResponseEntity.ok(response);
    }
}
