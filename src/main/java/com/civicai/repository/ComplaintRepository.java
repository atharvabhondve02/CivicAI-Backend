
package com.civicai.repository;

import com.civicai.entity.Complaint;
import com.civicai.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    List<Complaint> findByUser(User user);

    List<Complaint> findByDepartment(String department);

    List<Complaint> findByStatus(String status);

    long countByStatus(String status);

    long countByDepartment(String department);

    // Find nearby active complaints of the same category.
    @Query("""
        SELECT c FROM Complaint c
        WHERE LOWER(c.category) = LOWER(:category)
        AND c.duplicateOf IS NULL
        AND c.latitude IS NOT NULL
        AND c.longitude IS NOT NULL
        AND c.status NOT IN ('RESOLVED', 'CLOSED')
        AND (
            6371000 * ACOS(
                COS(RADIANS(:latitude)) *
                COS(RADIANS(c.latitude)) *
                COS(RADIANS(c.longitude) - RADIANS(:longitude)) +
                SIN(RADIANS(:latitude)) *
                SIN(RADIANS(c.latitude))
            )
        ) <= :radius
        ORDER BY c.createdAt DESC
    """)
    List<Complaint> findNearbyComplaints(
            @Param("category") String category,
            @Param("latitude") Double latitude,
            @Param("longitude") Double longitude,
            @Param("radius") Double radius
    );

    // Count the master complaint and all linked citizen reports.
    @Query("""
        SELECT COUNT(c) FROM Complaint c
        WHERE c.id = :masterId
        OR c.duplicateOf.id = :masterId
    """)
    long countAllReportsForMaster(
            @Param("masterId") Long masterId
    );

    // Fetch all reports linked to a master complaint.
    List<Complaint> findByDuplicateOf(Complaint masterComplaint);

    // Fetch only main complaints for officer tasks.
    List<Complaint> findByDepartmentAndDuplicateOfIsNull(
            String department
    );

    // Fetch only main complaints for admin views.
    List<Complaint> findByDuplicateOfIsNull();

    // Fetch officer tasks in descending priority order.
    List<Complaint> findByDepartmentAndDuplicateOfIsNullOrderByPriorityScoreDescCreatedAtAsc(
            String department
    );

    // Fetch all main complaints in descending priority order.
    List<Complaint> findByDuplicateOfIsNullOrderByPriorityScoreDescCreatedAtAsc();
}
