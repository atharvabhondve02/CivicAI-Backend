
package com.civicai.repository;

import com.civicai.entity.Reward;
import com.civicai.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RewardRepository extends JpaRepository<Reward, Long> {

    List<Reward> findByUserOrderByCreatedAtDesc(User user);

    List<Reward> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COALESCE(SUM(r.points), 0) FROM Reward r WHERE r.user = :user")
    long getTotalPointsByUser(@Param("user") User user);

    boolean existsByComplaint_Id(Long complaintId);
}
