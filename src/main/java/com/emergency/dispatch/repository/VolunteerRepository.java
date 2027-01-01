package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.Volunteer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VolunteerRepository extends JpaRepository<Volunteer, Long> {

    List<Volunteer> findByHubId(Long hubId);

    boolean existsByHubId(Long hubId);

    /** Verified, available, with a position, and with no waiting or accepted offer. */
    @Query("""
            SELECT new com.emergency.dispatch.repository.VolunteerCandidate(v.id, v.latitude, v.longitude, v.tier)
            FROM Volunteer v
            WHERE v.verified = true
              AND v.status = com.emergency.dispatch.entity.enums.VolunteerStatus.AVAILABLE
              AND v.latitude IS NOT NULL
              AND v.longitude IS NOT NULL
              AND NOT EXISTS (
                  SELECT a.id FROM Assignment a
                  WHERE a.volunteer = v
                    AND a.status IN (com.emergency.dispatch.entity.enums.AssignmentStatus.ASSIGNED,
                                     com.emergency.dispatch.entity.enums.AssignmentStatus.ACCEPTED))
            ORDER BY v.id
            """)
    List<VolunteerCandidate> findCandidates();

    /** Only the id, so the row can be locked and read fresh afterwards. */
    @Query("""
            SELECT v.id FROM Volunteer v
            WHERE v.phoneNumber = :phoneNumber
              AND v.verified = true
              AND v.status = com.emergency.dispatch.entity.enums.VolunteerStatus.AVAILABLE
            ORDER BY v.id
            """)
    List<Long> findVerifiedAvailableIdsByPhone(@Param("phoneNumber") String phoneNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Volunteer v WHERE v.id = :id")
    Optional<Volunteer> findByIdForUpdate(@Param("id") Long id);
}
