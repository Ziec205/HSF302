package com.morningleaf.mvc.config;

import com.morningleaf.mvc.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.payos.PayOS;

/**
 * V14: PayOS client built from .env (PAYOS_CLIENT_ID, PAYOS_API_KEY, PAYOS_CHECKSUM_KEY).
 * The client is created on first use, so the app still starts when the keys are not filled in yet.
 */
@Component
public class PayOSConfig {

    private final String clientId;
    private final String apiKey;
    private final String checksumKey;
    private final String baseUrl;
    private PayOS client;

    public PayOSConfig(@Value("${payos.client-id:}") String clientId,
                       @Value("${payos.api-key:}") String apiKey,
                       @Value("${payos.checksum-key:}") String checksumKey,
                       @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.clientId = clientId;
        this.apiKey = apiKey;
        this.checksumKey = checksumKey;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public boolean isConfigured() {
        return !clientId.isBlank() && !apiKey.isBlank() && !checksumKey.isBlank();
    }

    public synchronized PayOS client() {
        if (!isConfigured()) {
            throw new BusinessException("Online payment is not available yet (PayOS keys are missing in .env). Please pay at the counter.");
        }
        if (client == null) {
            client = new PayOS(clientId, apiKey, checksumKey);
        }
        return client;
    }

    /** Public URL of this app, used for PayOS return / cancel links. */
    public String getBaseUrl() {
        return baseUrl;
    }
}
