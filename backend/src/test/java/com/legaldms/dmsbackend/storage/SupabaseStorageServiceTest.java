package com.legaldms.dmsbackend.storage;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SupabaseStorageServiceTest {

    private static final String SECRET = "test-service-key";

    private HttpServer server;
    private SupabaseStorageService storageService;
    private final AtomicReference<CapturedRequest> lastRequest = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        storageService = new SupabaseStorageService(baseUrl, SECRET, "documents");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void uploadsEncryptedFileAsOctetStreamWithSecretHeaders() throws IOException {
        Path file = Files.createTempFile("infoveri-storage-test-", ".ive");
        try {
            byte[] content = "IVE1-test-content".getBytes(StandardCharsets.US_ASCII);
            Files.write(file, content);
            server.createContext("/storage/v1/object/documents/case/doc/v1.ive", exchange -> {
                byte[] body = exchange.getRequestBody().readAllBytes();
                lastRequest.set(new CapturedRequest(
                        exchange.getRequestMethod(),
                        exchange.getRequestURI().getPath(),
                        exchange.getRequestHeaders().getFirst("Authorization"),
                        exchange.getRequestHeaders().getFirst("apikey"),
                        exchange.getRequestHeaders().getFirst("Content-Type"),
                        exchange.getRequestHeaders().getFirst("x-upsert"),
                        body));
                respond(exchange, 200, new byte[0]);
            });

            storageService.upload("case/doc/v1.ive", file);

            CapturedRequest request = lastRequest.get();
            assertThat(request.method()).isEqualTo("POST");
            assertThat(request.path()).isEqualTo("/storage/v1/object/documents/case/doc/v1.ive");
            assertThat(request.authorization()).isEqualTo("Bearer " + SECRET);
            assertThat(request.apiKey()).isEqualTo(SECRET);
            assertThat(request.contentType()).startsWith("application/octet-stream");
            assertThat(request.upsert()).isEqualTo("false");
            assertThat(request.body()).startsWith("IVE1".getBytes(StandardCharsets.US_ASCII));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void streamsDownloadThroughAuthenticatedEndpoint() throws IOException {
        byte[] content = "encrypted bytes".getBytes(StandardCharsets.UTF_8);
        server.createContext("/storage/v1/object/authenticated/documents/case/doc/v1.ive", exchange -> {
            lastRequest.set(new CapturedRequest(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    exchange.getRequestHeaders().getFirst("apikey"),
                    null, null, new byte[0]));
            exchange.getResponseHeaders().add("Content-Type", "application/octet-stream");
            respond(exchange, 200, content);
        });

        byte[] result = storageService.download("case/doc/v1.ive",
                input -> input.readAllBytes());

        assertThat(result).isEqualTo(content);
        assertThat(lastRequest.get().method()).isEqualTo("GET");
        assertThat(lastRequest.get().path())
                .isEqualTo("/storage/v1/object/authenticated/documents/case/doc/v1.ive");
        assertThat(lastRequest.get().authorization()).isEqualTo("Bearer " + SECRET);
    }

    @Test
    void downloadFailureBecomesStorageException() {
        server.createContext("/storage/v1/object/authenticated/documents/missing.ive",
                exchange -> respond(exchange, 404, "not found".getBytes(StandardCharsets.UTF_8)));

        assertThatThrownBy(() -> storageService.download("missing.ive", input -> input.readAllBytes()))
                .isInstanceOf(StorageException.class);
    }

    @Test
    void deleteTreatsNotFoundAsSuccessAndOtherErrorsAsFailure() {
        server.createContext("/storage/v1/object/documents/", exchange -> {
            if (exchange.getRequestURI().getPath().endsWith("/missing.ive")) {
                respond(exchange, 404, new byte[0]);
            } else if (exchange.getRequestURI().getPath().endsWith("/server-error.ive")) {
                respond(exchange, 500, new byte[0]);
            } else {
                respond(exchange, 200, new byte[0]);
            }
        });

        storageService.delete("ok.ive");
        storageService.delete("missing.ive");
        assertThatThrownBy(() -> storageService.delete("server-error.ive"))
                .isInstanceOf(StorageException.class);
    }

    @Test
    void rejectsBlankObjectNames() {
        assertThatThrownBy(() -> storageService.upload(" ", Path.of("x")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static void respond(HttpExchange exchange, int status, byte[] body) throws IOException {
        if (status == 404 || status == 500) {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
        }
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        if (body.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        } else {
            exchange.close();
        }
    }

    private record CapturedRequest(
            String method,
            String path,
            String authorization,
            String apiKey,
            String contentType,
            String upsert,
            byte[] body
    ) {
    }
}
