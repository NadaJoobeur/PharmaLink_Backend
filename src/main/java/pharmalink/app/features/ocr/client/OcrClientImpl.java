package pharmalink.app.features.ocr.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import pharmalink.app.features.ocr.dto.OcrExtractResponse;

// Cette classe appelle le microservice OCR via HTTP.
@Component
public class OcrClientImpl implements OcrClient {

    private static final String CRLF = "\r\n";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI ocrExtractUri;

    public OcrClientImpl(ObjectMapper objectMapper, @Value("${ocr.service.url}") String ocrServiceUrl) {
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        this.objectMapper = objectMapper;
        this.ocrExtractUri = URI.create(normalizeBaseUrl(ocrServiceUrl) + "/ocr/extract");
    }

    @Override
    public OcrExtractResponse extractPrescription(byte[] imageBytes, String filename, String contentType) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new OcrClientException("Le contenu image OCR est vide.");
        }

        String safeFilename = normalizeFilename(filename);
        MediaType safeContentType = resolveContentType(contentType);
        String boundary = "----PharmaLinkBoundary" + UUID.randomUUID().toString().replace("-", "");
        byte[] multipartBody = buildMultipartBody(boundary, safeFilename, safeContentType.toString(), imageBytes);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(ocrExtractUri)
                    .version(HttpClient.Version.HTTP_1_1)
                    .header("Accept", "application/json")
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String responseBody = response.body();
                String downstreamDetail = extractDownstreamDetail(responseBody);
                String message = downstreamDetail == null || downstreamDetail.isBlank()
                        ? "Le microservice OCR a retourne une erreur HTTP."
                        : "Le microservice OCR a retourne une erreur HTTP : " + downstreamDetail;
                throw new OcrClientException(message);
            }

            return objectMapper.readValue(response.body(), OcrExtractResponse.class);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new OcrClientException("L'appel OCR a ete interrompu.", exception);
        } catch (IOException exception) {
            throw new OcrClientException("Impossible d'executer l'appel OCR.", exception);
        }
    }

    private String normalizeBaseUrl(String value) {
        if (value == null || value.isBlank()) {
            return "http://127.0.0.1:5000";
        }

        String normalized = value.trim();
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }

    private String normalizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "ordonnance.jpg";
        }

        return filename.trim();
    }

    private MediaType resolveContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.IMAGE_JPEG;
        }

        try {
            return MediaType.parseMediaType(contentType.trim());
        } catch (IllegalArgumentException exception) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private byte[] buildMultipartBody(
            String boundary,
            String filename,
            String contentType,
            byte[] fileBytes
    ) {
        List<byte[]> parts = new ArrayList<>();
        StringBuilder headers = new StringBuilder();
        headers.append("--").append(boundary).append(CRLF);
        headers.append("Content-Disposition: form-data; name=\"file\"; filename=\"")
                .append(filename)
                .append("\"")
                .append(CRLF);
        headers.append("Content-Type: ").append(contentType).append(CRLF);
        headers.append(CRLF);

        parts.add(headers.toString().getBytes(StandardCharsets.UTF_8));
        parts.add(fileBytes);
        parts.add(CRLF.getBytes(StandardCharsets.UTF_8));
        parts.add(("--" + boundary + "--" + CRLF).getBytes(StandardCharsets.UTF_8));

        int totalLength = parts.stream().mapToInt(part -> part.length).sum();
        byte[] body = new byte[totalLength];
        int offset = 0;

        for (byte[] part : parts) {
            System.arraycopy(part, 0, body, offset, part.length);
            offset += part.length;
        }

        return body;
    }

    private String extractDownstreamDetail(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            if (root.hasNonNull("detail")) {
                return root.get("detail").asText();
            }

            if (root.hasNonNull("message")) {
                return root.get("message").asText();
            }
        } catch (IOException ignored) {
        }

        return responseBody.trim();
    }
}
