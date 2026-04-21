package com.example.MehdiDemoApplication.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RazorpayApiServiceTest {

    @Test
    void createOrderId_shouldThrowBadRequest_whenRazorpayDisabled() {
        RazorpayApiService service = service(false, "http://127.0.0.1:1", "key", "secret");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createOrderId(new BigDecimal("10.00"), "ORD-1")
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Razorpay is disabled", exception.getReason());
    }

    @Test
    void createOrderId_shouldThrowInternalServerError_whenCredentialsMissing() {
        RazorpayApiService service = service(true, "http://127.0.0.1:1", " ", "");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createOrderId(new BigDecimal("10.00"), "ORD-2")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), exception.getStatusCode().value());
        assertEquals("Razorpay credentials are not configured", exception.getReason());
    }

    @Test
    void createOrderId_shouldThrowBadRequest_whenAmountIsInvalid() {
        RazorpayApiService service = service(true, "http://127.0.0.1:1", "key", "secret");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createOrderId(new BigDecimal("10.001"), "ORD-3")
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Invalid payment amount", exception.getReason());
    }

    @Test
    void createOrderId_shouldReturnId_whenProviderReturnsSuccess() throws Exception {
        try (StubHttpServer server = new StubHttpServer(200, """
                {"id":"order_abc123"}
                """)) {
            RazorpayApiService service = service(true, server.baseUrl(), "rzp_test_key", "rzp_test_secret");

            String longReceipt = "ORD-12345678901234567890123456789012345678901234567890";
            String orderId = service.createOrderId(new BigDecimal("10.50"), longReceipt);

            assertEquals("order_abc123", orderId);
            assertEquals("/orders", server.requestPath());
            assertEquals(
                    "Basic " + Base64.getEncoder().encodeToString("rzp_test_key:rzp_test_secret".getBytes(StandardCharsets.UTF_8)),
                    server.authorizationHeader()
            );
            assertTrue(server.requestBody().contains("\"amount\":1050"));
            assertTrue(server.requestBody().contains("\"currency\":\"INR\""));
            assertTrue(server.requestBody().contains("\"payment_capture\":1"));
            assertTrue(server.requestBody().contains("\"receipt\":\"" + longReceipt.substring(0, 40) + "\""));
        }
    }

    @Test
    void createOrderId_shouldThrowBadGateway_whenProviderReturnsNon2xx() throws Exception {
        try (StubHttpServer server = new StubHttpServer(500, """
                {"error":"provider_down"}
                """)) {
            RazorpayApiService service = service(true, server.baseUrl(), "key", "secret");

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.createOrderId(new BigDecimal("10.00"), "ORD-4")
            );

            assertEquals(HttpStatus.BAD_GATEWAY.value(), exception.getStatusCode().value());
            assertEquals("Failed to create Razorpay order", exception.getReason());
        }
    }

    @Test
    void createOrderId_shouldThrowBadGateway_whenProviderResponseHasNoId() throws Exception {
        try (StubHttpServer server = new StubHttpServer(200, """
                {"status":"ok"}
                """)) {
            RazorpayApiService service = service(true, server.baseUrl(), "key", "secret");

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.createOrderId(new BigDecimal("10.00"), "ORD-5")
            );

            assertEquals(HttpStatus.BAD_GATEWAY.value(), exception.getStatusCode().value());
            assertEquals("Invalid Razorpay order response", exception.getReason());
        }
    }

    @Test
    void verifyPaymentSignature_shouldReturnFalse_whenAnyFieldIsBlank() {
        RazorpayApiService service = service(true, "http://127.0.0.1:1", "", "");

        boolean valid = service.verifyPaymentSignature(" ", "pay_1", "sig_1");

        assertEquals(false, valid);
    }

    @Test
    void verifyPaymentSignature_shouldThrowInternalServerError_whenCredentialsMissing() {
        RazorpayApiService service = service(true, "http://127.0.0.1:1", "", "");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.verifyPaymentSignature("order_1", "pay_1", "sig_1")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), exception.getStatusCode().value());
        assertEquals("Razorpay credentials are not configured", exception.getReason());
    }

    @Test
    void verifyPaymentSignature_shouldReturnTrue_whenSignatureMatches() {
        RazorpayApiService service = service(true, "http://127.0.0.1:1", "key", "secret");
        String signature = hmacSha256("order_1|pay_1", "secret").toUpperCase();

        boolean valid = service.verifyPaymentSignature("order_1", "pay_1", signature);

        assertEquals(true, valid);
    }

    @Test
    void verifyPaymentSignature_shouldReturnFalse_whenSignatureDoesNotMatch() {
        RazorpayApiService service = service(true, "http://127.0.0.1:1", "key", "secret");

        boolean valid = service.verifyPaymentSignature("order_1", "pay_1", "not-valid");

        assertEquals(false, valid);
    }

    private RazorpayApiService service(boolean enabled, String baseUrl, String keyId, String keySecret) {
        RazorpayApiService service = new RazorpayApiService(new ObjectMapper());
        ReflectionTestUtils.setField(service, "enabled", enabled);
        ReflectionTestUtils.setField(service, "baseUrl", baseUrl);
        ReflectionTestUtils.setField(service, "keyId", keyId);
        ReflectionTestUtils.setField(service, "keySecret", keySecret);
        return service;
    }

    private String hmacSha256(String payload, String secret) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static final class StubHttpServer implements AutoCloseable {
        private final ServerSocket serverSocket;
        private final Thread serverThread;
        private final int statusCode;
        private final String responseBody;

        private volatile String requestPath;
        private volatile String authorizationHeader;
        private volatile String requestBody;
        private volatile RuntimeException serverFailure;

        private StubHttpServer(int statusCode, String responseBody) throws IOException {
            this.serverSocket = new ServerSocket(0);
            this.statusCode = statusCode;
            this.responseBody = responseBody.strip();
            this.serverThread = new Thread(this::serveOneRequest, "razorpay-test-server");
            this.serverThread.start();
        }

        private void serveOneRequest() {
            try (Socket socket = serverSocket.accept()) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
                );
                OutputStream output = socket.getOutputStream();

                String requestLine = reader.readLine();
                if (requestLine != null) {
                    String[] parts = requestLine.split(" ");
                    if (parts.length > 1) {
                        this.requestPath = parts[1];
                    }
                }

                int contentLength = 0;
                String line;
                while ((line = reader.readLine()) != null && !line.isEmpty()) {
                    int separator = line.indexOf(':');
                    if (separator < 0) {
                        continue;
                    }
                    String headerName = line.substring(0, separator).trim();
                    String headerValue = line.substring(separator + 1).trim();
                    if ("Authorization".equalsIgnoreCase(headerName)) {
                        this.authorizationHeader = headerValue;
                    }
                    if ("Content-Length".equalsIgnoreCase(headerName)) {
                        contentLength = Integer.parseInt(headerValue);
                    }
                }

                this.requestBody = readFixedLengthBody(reader, contentLength);

                byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
                String response = "HTTP/1.1 " + statusCode + " " + reasonPhrase(statusCode) + "\r\n"
                        + "Content-Type: application/json\r\n"
                        + "Content-Length: " + body.length + "\r\n"
                        + "Connection: close\r\n\r\n";
                output.write(response.getBytes(StandardCharsets.UTF_8));
                output.write(body);
                output.flush();
            } catch (Exception ex) {
                this.serverFailure = new RuntimeException("Stub server failed", ex);
            }
        }

        private String baseUrl() {
            return "http://127.0.0.1:" + serverSocket.getLocalPort();
        }

        private String requestPath() {
            return requestPath;
        }

        private String authorizationHeader() {
            return authorizationHeader;
        }

        private String requestBody() {
            return requestBody == null ? "" : requestBody;
        }

        private static String readFixedLengthBody(BufferedReader reader, int contentLength) throws IOException {
            if (contentLength <= 0) {
                return "";
            }
            char[] bodyChars = new char[contentLength];
            int read = 0;
            while (read < bodyChars.length) {
                int count = reader.read(bodyChars, read, bodyChars.length - read);
                if (count < 0) {
                    break;
                }
                read += count;
            }
            return new String(bodyChars, 0, read);
        }

        @Override
        public void close() throws Exception {
            serverSocket.close();
            serverThread.join(2000);
            if (serverFailure != null) {
                throw serverFailure;
            }
        }

        private static String reasonPhrase(int statusCode) {
            return switch (statusCode) {
                case 200 -> "OK";
                case 500 -> "Internal Server Error";
                default -> "Error";
            };
        }
    }
}
