package com.ankush.iot.platform.identity.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        boolean mustChangePassword
) {
    public static LoginResponse bearer(String accessToken, long expiresIn, boolean mustChangePassword) {
        return new LoginResponse(accessToken, "Bearer", expiresIn, mustChangePassword);
    }
}
