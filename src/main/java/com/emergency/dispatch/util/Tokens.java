package com.emergency.dispatch.util;

import java.security.SecureRandom;
import java.util.Base64;

/** Random, unguessable tokens for links that open one incident without a login. */
public final class Tokens {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Tokens() {
    }

    /** @return 22 URL-safe characters holding 128 random bits */
    public static String newToken() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
