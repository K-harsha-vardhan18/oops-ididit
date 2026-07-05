package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.Assignment;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByRequestId(Long requestId);

    List<Assignment> findByVolunteerId(Long volunteerId);

    boolean existsByVolunteerIdAndStatusIn(Long volunteerId, Collection<AssignmentStatus> statuses);

    boolean existsByRequestIdAndStatusIn(Long requestId, Collection<AssignmentStatus> statuses);

    Optional<Assignment> findByVolunteerIdAndStatusIn(Long volunteerId, Collection<AssignmentStatus> statuses);

    List<Assignment> findByRequestIdAndStatusIn(Long requestId, Collection<AssignmentStatus> statuses);

    Optional<Assignment> findFirstByRequestIdAndStatusIn(Long requestId, Collection<AssignmentStatus> statuses);
}
