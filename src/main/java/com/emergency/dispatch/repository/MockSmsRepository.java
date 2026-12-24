package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.MockSms;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** MOCK: simulated text messages. */
@Repository
public interface MockSmsRepository extends JpaRepository<MockSms, Long> {

    List<MockSms> findAllByOrderByIdDesc();
}
