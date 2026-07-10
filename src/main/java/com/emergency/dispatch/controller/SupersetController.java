package com.emergency.dispatch.controller;

import com.emergency.dispatch.dto.superset.SupersetGuestTokenResponse;
import com.emergency.dispatch.service.SupersetGuestTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/superset")
@RequiredArgsConstructor
public class SupersetController {

    private final SupersetGuestTokenService supersetGuestTokenService;

    @GetMapping("/guest-token")
    public SupersetGuestTokenResponse guestToken() {
        return new SupersetGuestTokenResponse(supersetGuestTokenService.createGuestToken());
    }
}
