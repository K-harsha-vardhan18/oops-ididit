package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.incident.InboundSmsRequest;
import com.emergency.dispatch.dto.incident.InboundSmsResult;
import com.emergency.dispatch.service.InboundSmsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * MOCK: stands in for a real SMS service passing on a message. Nothing calls it by itself; the
 * dispatcher pastes a message into the console. Needs the PIN.
 */
@RestController
@RequestMapping("/mock/sms")
@RequiredArgsConstructor
public class MockSmsController {

    private final InboundSmsService inboundSms;

    @PostMapping("/inbound")
    public InboundSmsResult receive(@Valid @RequestBody InboundSmsRequest request) {
        return inboundSms.receive(request);
    }
}
