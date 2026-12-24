package com.emergency.dispatch.config;

import com.emergency.dispatch.exception.BusinessException;
import com.emergency.dispatch.exception.ErrorCodes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Lets only the holder of the dispatcher PIN use the paths listed in {@link PinConfig}.
 * If no PIN is set, a random one is made at startup and printed in the terminal.
 */
@Slf4j
@Component
public class PinInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Dispatcher-Pin";

    private final byte[] pin;

    public PinInterceptor(DispatchProperties properties) {
        String value = properties.pin();
        if (value == null || value.isBlank()) {
            value = "%08d".formatted(new SecureRandom().nextInt(100_000_000));
            log.warn("""


                    ==============================================
                      Dispatcher PIN for this run: {}
                      Set DISPATCHER_PIN to choose your own.
                    ==============================================
                    """, value);
        }
        this.pin = value.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Browsers ask permission first (CORS preflight) and cannot send the PIN with that question.
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }
        String given = request.getHeader(HEADER);
        // isEqual takes the same time wherever the first difference is, so timing gives no hints.
        if (given == null || !MessageDigest.isEqual(pin, given.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException("Dispatcher PIN is missing or wrong", HttpStatus.UNAUTHORIZED,
                    ErrorCodes.PIN_REQUIRED);
        }
        return true;
    }
}
