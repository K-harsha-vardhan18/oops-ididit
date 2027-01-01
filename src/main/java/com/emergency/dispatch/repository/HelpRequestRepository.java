package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.HelpRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HelpRequestRepository extends JpaRepository<HelpRequest, Long> {

    boolean existsByHubId(Long hubId);

    List<HelpRequest> findAllByOrderByIdDesc();

    /** Locks the incident row, so changes to one incident happen one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM HelpRequest r WHERE r.id = :id")
    Optional<HelpRequest> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT r.id FROM HelpRequest r WHERE r.reporterToken = :token")
    Optional<Long> findIdByReporterToken(@Param("token") String token);

    @Query("SELECT r.id FROM HelpRequest r WHERE r.ambulanceToken = :token")
    Optional<Long> findIdByAmbulanceToken(@Param("token") String token);

    /**
     * Open incidents with a location where at least one of the two searches is not filled and has no waiting
     * offer. Those where nobody has accepted come first, then the oldest.
     */
    @Query("""
            SELECT r.id FROM HelpRequest r
            WHERE r.status IN (com.emergency.dispatch.entity.enums.RequestStatus.CREATED,
                               com.emergency.dispatch.entity.enums.RequestStatus.UNASSIGNED,
                               com.emergency.dispatch.entity.enums.RequestStatus.ASSIGNED)
              AND r.latitude IS NOT NULL
              AND r.longitude IS NOT NULL
              AND (NOT EXISTS (
                       SELECT a.id FROM Assignment a
                       WHERE a.request = r AND a.forNearest = true
                         AND a.status IN (com.emergency.dispatch.entity.enums.AssignmentStatus.ASSIGNED,
                                          com.emergency.dispatch.entity.enums.AssignmentStatus.ACCEPTED))
                   OR NOT EXISTS (
                       SELECT a.id FROM Assignment a
                       WHERE a.request = r AND a.forDriver = true
                         AND a.status IN (com.emergency.dispatch.entity.enums.AssignmentStatus.ASSIGNED,
                                          com.emergency.dispatch.entity.enums.AssignmentStatus.ACCEPTED)))
            ORDER BY CASE WHEN r.status = com.emergency.dispatch.entity.enums.RequestStatus.ASSIGNED
                          THEN 1 ELSE 0 END, r.createdAt, r.id
            """)
    List<Long> findIdsWithOpenSearch();
}
