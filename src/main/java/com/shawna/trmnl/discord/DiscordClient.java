package com.shawna.trmnl.discord;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

public final class DiscordClient {

    private static final int MAX_CONTENT_LENGTH = 2_000;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final URI webhookUri;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public DiscordClient(String webhookUrl) {
        this(
                URI.create(requireNonBlank(webhookUrl, "webhookUrl")),
                HttpClient.newBuilder()
                        .connectTimeout(CONNECT_TIMEOUT)
                        .build(),
                new ObjectMapper()
        );
    }

    DiscordClient(
            URI webhookUri,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.webhookUri = addWaitParameter(
                Objects.requireNonNull(webhookUri, "webhookUri")
        );
        this.httpClient = Objects.requireNonNull(
                httpClient,
                "httpClient"
        );
        this.objectMapper = Objects.requireNonNull(
                objectMapper,
                "objectMapper"
        );
    }

    public void sendMessage(String content) {
        String validatedContent = requireNonBlank(content, "content");

        if (validatedContent.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException(
                    "Discord message exceeds "
                            + MAX_CONTENT_LENGTH
                            + " characters"
            );
        }

        WebhookPayload payload = new WebhookPayload(
                validatedContent,
                new AllowedMentions(List.of())
        );

        HttpRequest request = HttpRequest.newBuilder(webhookUri)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(
                        HttpRequest.BodyPublishers.ofString(
                                serialize(payload)
                        )
                )
                .build();

        HttpResponse<String> response = send(request);

        if (response.statusCode() < 200
                || response.statusCode() >= 300) {

            throw new IllegalStateException(
                    "Discord webhook returned HTTP "
                            + response.statusCode()
                            + ": "
                            + summarize(response.body())
            );
        }
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while sending Discord message",
                    exception
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to send Discord message",
                    exception
            );
        }
    }

    private String serialize(WebhookPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Unable to create Discord webhook JSON",
                    exception
            );
        }
    }

    private static URI addWaitParameter(URI webhookUri) {
        String separator = webhookUri.getRawQuery() == null
                ? "?"
                : "&";

        return URI.create(
                webhookUri + separator + "wait=true"
        );
    }

    private static String requireNonBlank(
            String value,
            String name
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    name + " must not be blank"
            );
        }

        return value;
    }

    private static String summarize(String body) {
        if (body == null || body.isBlank()) {
            return "<empty response>";
        }

        int maximumLength = 500;

        return body.length() <= maximumLength
                ? body
                : body.substring(0, maximumLength) + "...";
    }

    private record WebhookPayload(
            String content,
            @JsonProperty("allowed_mentions")
            AllowedMentions allowedMentions
    ) {
    }

    private record AllowedMentions(
            List<String> parse
    ) {
    }
}