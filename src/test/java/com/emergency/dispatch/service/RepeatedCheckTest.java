package com.emergency.dispatch.service;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.support.IncidentTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The other tests start the repeated job by hand. Here it runs by itself, as in the real app. */
@TestPropertySource(properties = "dispatch.offer-check-interval=50ms")
@DirtiesContext
class RepeatedCheckTest extends IncidentTestBase {

    @Value("${spring.datasource.hikari.maximum-pool-size}") private int connections;
    @Value("${server.tomcat.threads.max}") private int requestThreads;

    @Test
    void offersExpireByThemselves() throws Exception {
        volunteer(1, Tier.HELPER, 1);
        volunteer(2, Tier.HELPER, 2);
        Long incident = raise().id();
        String token = waitingOffer(incident).getToken();
        clock.advance(Duration.ofSeconds(30));

        for (int tries = 0; tries < 100 && offerStatus(token) == AssignmentStatus.ASSIGNED; tries++) {
            Thread.sleep(50);
        }
        assertEquals(AssignmentStatus.EXPIRED, offerStatus(token));
    }

    /** See application.yml. With fewer, reports that arrive together wait for each other for 30 seconds. */
    @Test
    void thereAreEnoughDatabaseConnectionsForEveryRequestThread() {
        assertTrue(connections >= 2 * requestThreads + 2);
    }
}
