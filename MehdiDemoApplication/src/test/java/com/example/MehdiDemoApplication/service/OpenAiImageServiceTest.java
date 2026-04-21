package com.example.MehdiDemoApplication.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class OpenAiImageServiceTest {

    @Test
    void generateImage_shouldThrow500_whenApiKeyIsMissing() {
        OpenAiImageService service = new OpenAiImageService(
                "http://127.0.0.1:65535",
                "",
                "dall-e-3",
                "1024x1024",
                "",
                "url"
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.generateImage("prompt", "style", "area", "complexity")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), exception.getStatusCode().value());
        assertNotNull(exception.getReason());
        assertTrue(exception.getReason().contains("OPENAI_API_KEY is missing"));
    }

    @Test
    void generateImage_shouldReturnUrl_whenProviderRespondsWithData() throws Exception {
        try (StubHttpServer server = new StubHttpServer(
                200,
                """
                {"data":[{"url":"https://images.example.com/generated.png"}]}
                """
        )) {
            OpenAiImageService service = new OpenAiImageService(
                    server.baseUrl(),
                    "test-key",
                    "dall-e-3",
                    "1024x1024",
                    "",
                    "url"
            );

            String imageUrl = service.generateImage(
                    "Bridal floral pattern",
                    "Bridal",
                    "Full Hands",
                    "Heavy"
            );

            assertEquals("https://images.example.com/generated.png", imageUrl);
            assertEquals("/images/generations", server.requestPath());
            assertEquals("Bearer test-key", server.authorizationHeader());
            assertTrue(server.requestBody().contains("\"model\":\"dall-e-3\""));
            assertTrue(server.requestBody().contains("\"response_format\":\"url\""));
            assertTrue(server.requestBody().contains("Prompt-Version: v2"));
            assertTrue(server.requestBody().contains("Style: Bridal"));
            assertTrue(server.requestBody().contains("Avoid: blurry lines"));
        }
    }

    @Test
    void generateImage_shouldThrowBadGateway_whenProviderReturnsHttpError() throws Exception {
        try (StubHttpServer server = new StubHttpServer(
                400,
                """
                {"error":"invalid_request"}
                """
        )) {
            OpenAiImageService service = new OpenAiImageService(
                    server.baseUrl(),
                    "test-key",
                    "dall-e-3",
                    "1024x1024",
                    "",
                    "url"
            );

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.generateImage("prompt", "style", "area", "complexity")
            );

            assertEquals(HttpStatus.BAD_GATEWAY.value(), exception.getStatusCode().value());
            assertTrue(exception.getReason().contains("Image provider error 400"));
            assertTrue(exception.getReason().contains("invalid_request"));
        }
    }

    @Test
    void generateImage_shouldReturnDataUrl_whenProviderRespondsWithB64Json() throws Exception {
        try (StubHttpServer server = new StubHttpServer(
                200,
                """
                {"data":[{"b64_json":"iVBORw0KGgoAAAANSUhEUgAAAAUA"}]}
                """
        )) {
            OpenAiImageService service = new OpenAiImageService(
                    server.baseUrl(),
                    "test-key",
                    "dall-e-3",
                    "1024x1024",
                    "",
                    "b64_json"
            );

            String imageDataUrl = service.generateImage("prompt", "style", "area", "complexity");

            assertEquals("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAUA", imageDataUrl);
            assertTrue(server.requestBody().contains("\"response_format\":\"b64_json\""));
        }
    }

    @Test
    void generateImage_shouldThrowBadGateway_whenProviderReturnsEmptyData() throws Exception {
        try (StubHttpServer server = new StubHttpServer(
                200,
                """
                {"data":[]}
                """
        )) {
            OpenAiImageService service = new OpenAiImageService(
                    server.baseUrl(),
                    "test-key",
                    "dall-e-3",
                    "1024x1024",
                    "",
                    "url"
            );

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.generateImage("prompt", "style", "area", "complexity")
            );

            assertEquals(HttpStatus.BAD_GATEWAY.value(), exception.getStatusCode().value());
            assertEquals("Image provider returned an empty response.", exception.getReason());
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
            this.serverThread = new Thread(this::serveOneRequest, "openai-test-server");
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
                boolean chunkedTransfer = false;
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
                    if ("Transfer-Encoding".equalsIgnoreCase(headerName)
                            && headerValue.toLowerCase().contains("chunked")) {
                        chunkedTransfer = true;
                    }
                }

                if (chunkedTransfer) {
                    this.requestBody = readChunkedBody(reader);
                } else if (contentLength > 0) {
                    this.requestBody = readFixedLengthBody(reader, contentLength);
                } else {
                    this.requestBody = "";
                }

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

        private static String readChunkedBody(BufferedReader reader) throws IOException {
            StringBuilder bodyBuilder = new StringBuilder();

            while (true) {
                String chunkSizeLine = reader.readLine();
                if (chunkSizeLine == null) {
                    break;
                }
                String chunkSizeHex = chunkSizeLine.split(";", 2)[0].trim();
                int chunkSize = Integer.parseInt(chunkSizeHex, 16);
                if (chunkSize == 0) {
                    while (true) {
                        String trailer = reader.readLine();
                        if (trailer == null || trailer.isEmpty()) {
                            break;
                        }
                    }
                    break;
                }

                char[] chunk = new char[chunkSize];
                int read = 0;
                while (read < chunkSize) {
                    int count = reader.read(chunk, read, chunkSize - read);
                    if (count < 0) {
                        break;
                    }
                    read += count;
                }
                bodyBuilder.append(chunk, 0, read);

                reader.readLine();
            }

            return bodyBuilder.toString();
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
                case 400 -> "Bad Request";
                default -> "Error";
            };
        }
    }
}
