package com.company.attendance.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AppConfig {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration}")
    private long jwtExpiration;

    @Value("${app.jwt.refresh-expiration}")
    private long jwtRefreshExpiration;

    @Value("${app.qr.signing-secret}")
    private String qrSigningSecret;

    @Value("${app.qr.rotation-interval:60}")
    private int qrRotationInterval;

    @Value("${app.web.base-url}")
    private String webBaseUrl;

    public String getJwtSecret() { return jwtSecret; }
    public long getJwtExpiration() { return jwtExpiration; }
    public long getJwtRefreshExpiration() { return jwtRefreshExpiration; }
    public String getQrSigningSecret() { return qrSigningSecret; }
    public int getQrRotationInterval() { return qrRotationInterval; }
    public String getWebBaseUrl() { return webBaseUrl; }
}
