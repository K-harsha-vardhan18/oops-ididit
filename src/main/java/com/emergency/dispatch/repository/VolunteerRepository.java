package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VolunteerRepository extends JpaRepository<Volunteer, Long> {

    List<Volunteer> findByHubId(Long hubId);

    boolean existsByHubId(Long hubId);

    @Query("""
            SELECT v FROM Volunteer v
            WHERE v.hub.id = :hubId
              AND v.status = :status
              AND :speciality MEMBER OF v.specialities
            ORDER BY v.id ASC
            """)
    List<Volunteer> findEligibleForDispatch(
            @Param("hubId") Long hubId,
            @Param("status") VolunteerStatus status,
            @Param("speciality") Speciality speciality);
}
