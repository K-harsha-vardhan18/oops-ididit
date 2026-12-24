package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.IncidentNotice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IncidentNoticeRepository extends JpaRepository<IncidentNotice, Long> {

    Optional<IncidentNotice> findFirstByRequestIdOrderByIdDesc(Long requestId);

    List<IncidentNotice> findByRequestIdOrderByIdDesc(Long requestId);
}
