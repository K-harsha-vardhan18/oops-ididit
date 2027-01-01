package com.emergency.dispatch;

import com.emergency.dispatch.dto.hub.HubRequest;
import com.emergency.dispatch.dto.request.HelpRequestCreateRequest;
import com.emergency.dispatch.dto.request.HelpRequestResponse;
import com.emergency.dispatch.dto.volunteer.VolunteerRequest;
import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Urgency;
import com.emergency.dispatch.service.AssignmentService;
import com.emergency.dispatch.service.HelpRequestService;
import com.emergency.dispatch.service.HubService;
import com.emergency.dispatch.service.VolunteerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Starts the whole app and runs one request through a real (embedded) database. */
@SpringBootTest
@Transactional
class EmbeddedDatabaseTest {

    @Autowired private DataSource dataSource;
    @Autowired private HubService hubService;
    @Autowired private VolunteerService volunteerService;
    @Autowired private HelpRequestService helpRequestService;
    @Autowired private AssignmentService assignmentService;

    @Test
    void appStartsOnH2AndDispatchesARequest() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertEquals("H2", connection.getMetaData().getDatabaseProductName());
        }

        Long hubId = hubService.create(HubRequest.builder()
                .name("Demo hub").latitude(21.07).longitude(84.34).build()).getId();
        volunteerService.create(VolunteerRequest.builder()
                .name("Demo Volunteer").phoneNumber("0000000001").hubId(hubId)
                .specialities(Set.of(Speciality.MEDICAL))
                .latitude(21.0).longitude(84.44).verified(true).build());

        HelpRequestResponse request = helpRequestService.create(HelpRequestCreateRequest.builder()
                .requestType(Speciality.MEDICAL).urgency(Urgency.HIGH)
                .latitude(21.0).longitude(84.4).build());
        assertEquals(RequestStatus.CREATED, request.getStatus());

        var offers = assignmentService.findAll();
        assertEquals(1, offers.size());
        assertEquals(AssignmentStatus.ASSIGNED, offers.getFirst().getStatus());

        assignmentService.accept(offers.getFirst().getId());
        assertEquals(RequestStatus.ASSIGNED, helpRequestService.findById(request.getId()).getStatus());
        assertTrue(offers.getFirst().getAssignedAt() != null);
    }
}
