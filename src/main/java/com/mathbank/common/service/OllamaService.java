package com.mathbank.common.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
public class OllamaService {

    private final RestClient restClient;
    private final String model;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaService(@Value("${ollama.base-url}") String baseUrl,
                          @Value("${ollama.model}") String model) {
        this.restClient = RestClient.create(baseUrl);
        this.model = model;
    }

    public Map<String, String> suggestTags(String problemContent) {
        String prompt = """
                너는 수학 문제를 분류하는 전문가야.
                아래 수학 문제를 분석해서 태그를 추천해줘.

                [문제 내용]
                %s

                아래 JSON 형식으로만 답해줘. 다른 말은 하지마.
                {
                  "grade": "중1/중2/중3/고1/고2/고3 중 하나",
                  "semester": "1학기/2학기 중 하나",
                  "unit": "수와 연산/문자와 식/함수/기하/확률과 통계 중 하나",
                  "type": "개념확인/계산/서술/응용 중 하나",
                  "difficulty": "하/중/상 중 하나"
                }
                """.formatted(problemContent);

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("prompt", prompt);
        requestBody.put("stream", false);
        requestBody.put("format", "json");

        try {
            String rawResponse = restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            String responseText = objectMapper.readTree(rawResponse).path("response").asText();
            JsonNode tagJson = objectMapper.readTree(responseText);

            Map<String, String> tags = new LinkedHashMap<>();
            tags.put("grade", tagJson.path("grade").asText(null));
            tags.put("semester", tagJson.path("semester").asText(null));
            tags.put("unit", tagJson.path("unit").asText(null));
            tags.put("type", tagJson.path("type").asText(null));
            tags.put("difficulty", tagJson.path("difficulty").asText(null));
            return tags;
        } catch (Exception e) {
            log.warn("Ollama 태그 추천 실패: {}", e.getMessage());
            return null;
        }
    }

    public void streamAnswer(String problemContent, String answer, String explanation,
                              String userQuestion, HttpServletResponse response) {
        String prompt = """
                너는 친절한 수학 선생님이야.
                아래 문제와 해설을 참고해서 학생 질문에 답해줘.
                반드시 한국어로 답해줘.
                모르면 모른다고 해. 수학과 관련없는 질문엔 답하지마.

                [문제]
                %s

                [정답]
                %s

                [해설]
                %s

                [학생 질문]
                %s
                """.formatted(problemContent, answer,
                explanation == null ? "" : explanation, userQuestion);

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("prompt", prompt);
        requestBody.put("stream", true);

        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");

        try {
            restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .exchange((req, res) -> {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(res.getBody(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                if (line.isBlank()) {
                                    continue;
                                }
                                JsonNode node = objectMapper.readTree(line);
                                String chunk = node.path("response").asText("");
                                if (!chunk.isEmpty()) {
                                    writeEvent(response, chunk);
                                }
                                if (node.path("done").asBoolean(false)) {
                                    break;
                                }
                            }
                        }
                        return null;
                    });
        } catch (Exception e) {
            log.warn("Ollama 스트리밍 답변 실패: {}", e.getMessage());
            writeEvent(response, "AI 서비스 연결에 실패했습니다.");
        } finally {
            try {
                PrintWriter writer = response.getWriter();
                writer.write("data: [DONE]\n\n");
                writer.flush();
            } catch (IOException ignored) {
            }
        }
    }

    private void writeEvent(HttpServletResponse response, String text) {
        try {
            PrintWriter writer = response.getWriter();
            for (String line : text.split("\n", -1)) {
                writer.write("data: " + line + "\n");
            }
            writer.write("\n");
            writer.flush();
        } catch (IOException e) {
            log.warn("SSE 전송 실패: {}", e.getMessage());
        }
    }
}
