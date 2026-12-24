package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByRequestId(Long requestId);

    List<Assignment> findByRequestIdOrderByIdDesc(Long requestId);

    boolean existsByVolunteerId(Long volunteerId);

    boolean existsByVolunteerIdAndStatusIn(Long volunteerId, Collection<AssignmentStatus> statuses);

    boolean existsByRequestIdAndStatusIn(Long requestId, Collection<AssignmentStatus> statuses);

    List<Assignment> findByRequestIdAndStatusIn(Long requestId, Collection<AssignmentStatus> statuses);

    Optional<Assignment> findFirstByRequestIdAndStatusIn(Long requestId, Collection<AssignmentStatus> statuses);

    @Query("SELECT a.id FROM Assignment a WHERE a.token = :token")
    Optional<Long> findIdByToken(@Param("token") String token);

    /** Only the incident id, so the incident can be locked before the offer is read. */
    @Query("SELECT a.request.id FROM Assignment a WHERE a.id = :id")
    Optional<Long> findRequestIdById(@Param("id") Long id);

    @Query("""
            SELECT a.id FROM Assignment a
            WHERE a.status = com.emergency.dispatch.entity.enums.AssignmentStatus.ASSIGNED
              AND a.expiresAt <= :now
            ORDER BY a.expiresAt, a.id
            """)
    List<Long> findLateOfferIds(@Param("now") Instant now);
}
