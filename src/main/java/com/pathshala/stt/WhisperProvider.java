package com.pathshala.stt;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
@Slf4j
public class WhisperProvider implements SpeechToTextProvider {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public WhisperProvider(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${pathshala.stt.whisper.base-url}") String baseUrl,
            @Value("${pathshala.stt.whisper.api-key}") String apiKey,
            @Value("${pathshala.stt.whisper.model}") String model) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String transcribe(MultipartFile audioFile) {
        try {
            byte[] bytes = audioFile.getBytes();
            String filename = audioFile.getOriginalFilename() != null
                    ? audioFile.getOriginalFilename()
                    : "audio.webm";

            MultipartBodyBuilder builder = new MultipartBodyBuilder();
            builder.part("file", new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            }).contentType(MediaType.APPLICATION_OCTET_STREAM);
            builder.part("model", model);

            String response = webClient.post()
                    .uri("/audio/transcriptions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(builder.build()))
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode root = objectMapper.readTree(response);
            return root.path("text").asText();
        } catch (IOException e) {
            log.error("Failed to read audio file bytes: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process audio file", e);
        } catch (Exception e) {
            log.error("Whisper transcription failed: {}", e.getMessage(), e);
            throw new RuntimeException("Speech-to-text service unavailable: " + e.getMessage(), e);
        }
    }
}
