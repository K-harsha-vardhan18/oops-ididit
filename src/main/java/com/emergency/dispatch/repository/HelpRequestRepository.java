package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.HelpRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HelpRequestRepository extends JpaRepository<HelpRequest, Long> {

    boolean existsByHubId(Long hubId);
}
