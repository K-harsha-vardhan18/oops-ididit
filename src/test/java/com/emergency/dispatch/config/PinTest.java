package com.emergency.dispatch.config;

import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.support.IncidentTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(OutputCaptureExtension.class)
class PinTest extends IncidentTestBase {

    private static final List<String> PROTECTED = List.of(
            "GET /api/dispatcher/session", "GET /api/dispatcher/incidents", "POST /api/dispatcher/incidents",
            "GET /api/dispatcher/incidents/1", "PUT /api/dispatcher/incidents/1/location",
            "POST /api/dispatcher/incidents/1/seen", "GET /api/dispatcher/incidents/1/options",
            "POST /api/dispatcher/incidents/1/instructions", "POST /api/dispatcher/incidents/1/cancel",
            "POST /api/dispatcher/incidents/1/complete", "GET /api/dispatcher/sms",
            "GET /api/requests", "POST /api/requests", "GET /api/requests/1", "PUT /api/requests/1/complete",
            "GET /api/assignments", "GET /api/assignments/1", "PUT /api/assignments/1/accept",
            "PUT /api/assignments/1/reject", "PUT /api/assignments/1/complete",
            "GET /api/volunteers", "POST /api/volunteers", "GET /api/volunteers/1", "PUT /api/volunteers/1",
            "DELETE /api/volunteers/1",
            "GET /api/hubs", "POST /api/hubs", "GET /api/hubs/1", "PUT /api/hubs/1", "DELETE /api/hubs/1",
            "POST /api/mock/sms/inbound");

    @Test
    void everyProtectedPathNeedsTheRightPin() throws Exception {
        for (String line : PROTECTED) {
            String[] parts = line.split(" ");
            for (String pin : new String[]{null, "", "wrong", "test-pin1"}) {
                Reply reply = call(parts[0], parts[1], "{}", pin);
                assertEquals(401, reply.status(), line);
                assertEquals("PIN_REQUIRED", reply.code(), line);
            }
        }
        assertEquals(204, call("GET", "/api/dispatcher/session", null, "test-pin").status());
        assertEquals(200, call("GET", "/api/volunteers", null, "test-pin").status());
    }

    @Test
    void openAndTokenPathsNeedNoPin() throws Exception {
        assertEquals(200, call("GET", "/api/public/map", null, null).status());
        Reply raised = call("POST", "/api/public/incidents", "{}", null);
        assertEquals(201, raised.status());
        String token = raised.body().get("token").asText();
        assertEquals("/r/" + token, raised.body().get("path").asText());
        assertEquals(200, call("GET", "/api/reporter/" + token, null, null).status());
    }

    @Test
    void browsersOnAnotherAddressCanAskFirstAndCanReadTheRefusal() throws Exception {
        mockMvc.perform(options("/api/dispatcher/incidents")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "X-Dispatcher-Pin"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Access-Control-Allow-Origin"))
                .andExpect(header().string("Access-Control-Allow-Headers", "X-Dispatcher-Pin"));
        mockMvc.perform(get("/api/dispatcher/incidents").header("Origin", "http://localhost:5173"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("Access-Control-Allow-Origin"));
    }

    @Test
    void withoutASettingARandomPinIsPrinted(CapturedOutput output) {
        PinInterceptor interceptor = new PinInterceptor(new DispatchProperties(" ", "http://localhost",
                Duration.ofSeconds(30), Duration.ofSeconds(1), Duration.ofSeconds(30),
                new DispatchProperties.DemoData(false), new CareTimings(3, 2, 2, 3, 3, 5)));
        Matcher printed = Pattern.compile("Dispatcher PIN for this run: (\\d{8})\\s").matcher(output.getAll());
        assertTrue(printed.find());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/hubs");
        request.addHeader(PinInterceptor.HEADER, printed.group(1));
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), this));
        for (String wrong : List.of("", " ")) {
            MockHttpServletRequest bad = new MockHttpServletRequest("GET", "/api/hubs");
            bad.addHeader(PinInterceptor.HEADER, wrong);
            assertThrows(BusinessException.class,
                    () -> interceptor.preHandle(bad, new MockHttpServletResponse(), this));
        }
    }

    @Test
    void aChosenPinIsNotPrinted(CapturedOutput output) {
        new PinInterceptor(new DispatchProperties("my-demo-pin", "http://localhost",
                Duration.ofSeconds(30), Duration.ofSeconds(1), Duration.ofSeconds(30),
                new DispatchProperties.DemoData(false), new CareTimings(3, 2, 2, 3, 3, 5)));
        assertFalse(output.getAll().contains("my-demo-pin"));
    }
}
