
package com.civicai.service;

import com.civicai.entity.User;
import com.civicai.repository.LeaderboardRepository;
import com.civicai.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LeaderboardService {

    private final LeaderboardRepository leaderboardRepository;
    private final UserRepository userRepository;

    public LeaderboardService(
            LeaderboardRepository leaderboardRepository,
            UserRepository userRepository) {
        this.leaderboardRepository = leaderboardRepository;
        this.userRepository = userRepository;
    }

    public List<Map<String, Object>> getLeaderboard() {

        List<Object[]> results =
                leaderboardRepository.findCitizenLeaderboard();

        List<Map<String, Object>> leaderboard = new ArrayList<>();

        int rank = 1;

        for (Object[] row : results) {

            Map<String, Object> citizen = new LinkedHashMap<>();

            citizen.put("rank", rank++);
            citizen.put("citizenId", row[0]);
            citizen.put("name", row[1]);
            citizen.put("totalPoints", row[2]);

            leaderboard.add(citizen);
        }

        return leaderboard;
    }

    public Map<String, Object> getMyRank(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!"CITIZEN".equals(user.getRole())) {
            throw new RuntimeException(
                    "Only citizens can view their rank");
        }

        List<Map<String, Object>> leaderboard =
                getLeaderboard();

        for (Map<String, Object> citizen : leaderboard) {

            if (user.getId().equals(
                    ((Number) citizen.get("citizenId")).longValue())) {

                Map<String, Object> result = new LinkedHashMap<>();

                result.put("rank", citizen.get("rank"));
                result.put("name", citizen.get("name"));
                result.put("totalPoints", citizen.get("totalPoints"));

                return result;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rank", null);
        result.put("name", user.getName());
        result.put("totalPoints", 0);

        return result;
    }
}
