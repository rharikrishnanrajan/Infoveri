package com.legaldms.dmsbackend.web;

import com.legaldms.dmsbackend.security.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes JSON error responses from servlet filters, before Spring MVC's
 * exception handling is available.
 */
public final class SecurityErrorWriter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SecurityErrorWriter() {
    }

    public static void write(HttpServletResponse response,
                             int status,
                             String error,
                             String message,
                             String path,
                             String code) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", OffsetDateTime.now(ZoneOffset.UTC).toString());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("path", path);
        if (code != null) {
            body.put("code", code);
        }
        String requestId = CorrelationIdFilter.currentRequestId();
        if (requestId != null) {
            body.put("requestId", requestId);
        }

        MAPPER.writeValue(response.getWriter(), body);
        response.getWriter().flush();
    }
}
