
package com.civicai.service;

import com.civicai.entity.Complaint;
import com.civicai.entity.Reward;
import com.civicai.entity.User;
import com.civicai.repository.RewardRepository;
import com.civicai.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RewardService {

    private final RewardRepository rewardRepository;
    private final UserRepository userRepository;

    public RewardService(
            RewardRepository rewardRepository,
            UserRepository userRepository) {

        this.rewardRepository = rewardRepository;
        this.userRepository = userRepository;
    }

    public long getTotalPoints(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return rewardRepository.getTotalPointsByUser(user);
    }

    public List<Reward> getRewardHistory(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return rewardRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional
    public void awardComplaintResolution(Complaint complaint) {

        if (complaint == null || complaint.getId() == null) {
            return;
        }

        if (!"RESOLVED".equalsIgnoreCase(complaint.getStatus())) {
            return;
        }

        if (rewardRepository.existsByComplaint_Id(complaint.getId())) {
            return;
        }

        User citizen = complaint.getUser();

        if (citizen == null ||
                !"CITIZEN".equalsIgnoreCase(citizen.getRole())) {
            return;
        }

        Reward reward = new Reward();

        reward.setUser(citizen);
        reward.setComplaint(complaint);
        reward.setPoints(20);
        reward.setReason(
                "Complaint #" + complaint.getId() +
                        " successfully resolved"
        );

        rewardRepository.save(reward);
    }
}
