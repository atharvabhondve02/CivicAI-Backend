
package com.civicai.repository;

import com.civicai.entity.Reward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LeaderboardRepository
        extends JpaRepository<Reward, Long> {

    @Query("""
        SELECT r.user.id, r.user.name, SUM(r.points)
        FROM Reward r
        WHERE r.user.role = 'CITIZEN'
        GROUP BY r.user.id, r.user.name
        ORDER BY SUM(r.points) DESC
    """)
    List<Object[]> findCitizenLeaderboard();
}
