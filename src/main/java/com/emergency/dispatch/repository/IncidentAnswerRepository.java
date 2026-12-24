package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.IncidentAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidentAnswerRepository extends JpaRepository<IncidentAnswer, Long> {

    List<IncidentAnswer> findByRequestIdOrderByIdAsc(Long requestId);
}
