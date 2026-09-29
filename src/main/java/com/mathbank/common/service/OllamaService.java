package com.mathbank.common.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OllamaService {

    private final RestClient restClient;
    private final String model;
    private final String visionModel;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaService(@Value("${ollama.base-url}") String baseUrl,
                          @Value("${ollama.model}") String model,
                          @Value("${ollama.vision-model}") String visionModel) {
        this.restClient = RestClient.create(baseUrl);
        this.model = model;
        this.visionModel = visionModel;
    }

    public Map<String, String> suggestTags(String problemContent) {
        String prompt = """
                너는 한국 중·고등학교 수학 교육과정을 잘 아는 분류 전문가야.
                아래 수학 문제를 분석해서 태그를 추천해줘.

                학년 판단 시 아래 단원별 기준을 참고해:
                - 정수와 유리수, 문자와 식 기초: 중1
                - 일차함수, 연립방정식: 중2
                - 이차방정식, 이차함수 기초, 인수분해: 중3
                - 이차함수 심화, 다항식, 경우의 수: 고1
                - 수열, 함수의 극한 등 심화 개념: 고2~고3
                문제에 등장하는 개념 중 가장 난이도가 높은 것을 기준으로 학년을 판단해.

                단원(unit) 판단 기준:
                - 수와 연산: 정수, 유리수, 소인수분해, 제곱근 등 수 체계
                - 문자와 식: 다항식, 방정식(일차/이차), 부등식, 인수분해
                - 함수: 일차함수, 이차함수 등 함수의 그래프와 성질
                - 기하: 도형의 성질, 합동, 닮음, 삼각비, 원
                - 확률과 통계: 경우의 수, 확률, 대푯값, 산포도

                예시1)
                문제: "다음 중 소수를 모두 고르시오. 2, 4, 7, 9, 11"
                답: {"grade": "중1", "semester": "1학기", "unit": "수와 연산", "type": "개념확인", "difficulty": "하"}

                예시2)
                문제: "이차방정식 x^2-5x+6=0의 두 근을 구하시오."
                답: {"grade": "중3", "semester": "1학기", "unit": "문자와 식", "type": "계산", "difficulty": "중"}

                이제 아래 문제를 같은 방식으로 분류해줘.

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
        requestBody.put("think", false);
        requestBody.put("options", Map.of("temperature", 0.2));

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
                문제에 직접 나오지 않은 수학 개념(예: 기울기, 인수분해 등 용어의 뜻)을 묻는 질문이라도,
                그 문제와 관련된 내용이면 네가 알고 있는 일반적인 수학 지식으로 친절하게 설명해줘.
                반드시 한국어 존댓말로 답해줘. (예: "~입니다", "~해요")
                수학과 전혀 관련 없는 질문(잡담, 날씨 등)일 때만 답할 수 없다고 해.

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
        requestBody.put("think", false);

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

    public Map<String, String> generateProblem(String grade, String unit, String difficulty, String type) {
        int seed = java.util.concurrent.ThreadLocalRandom.current().nextInt(1000, 9999);
        String prompt = """
                너는 수학 문제를 출제하는 전문가야.
                아래 조건에 맞는 수학 문제를 1개 만들어줘.

                [조건]
                - 학년: %s
                - 단원: %s
                - 난이도: %s
                - 유형: %s
                - 다양성 참고값: %d (문제 상황·숫자 조합을 이전과 다르게 만들기 위한 참고용일 뿐,
                  이 숫자 자체를 문제에 쓰지는 마)

                아래 JSON 형식으로만 답해줘. 다른 말은 하지마.
                {
                  "title": "문제 제목 (한 줄 요약)",
                  "content": "문제 본문 (수식은 $...$ 또는 $$...$$ 형식)",
                  "answer": "정답",
                  "explanation": "풀이 과정 (하나의 문자열, 단계 구분은 줄바꿈 \\n 사용)"
                }

                주의사항:
                - 수식은 반드시 LaTeX 형식으로 작성 ($x^2 + 2x + 1 = 0$)
                - 반드시 위에서 지정한 단원(%s) 범위 안의 개념만 사용해
                - 계수와 상수는 계산이 쉬운 -20~20 범위의 정수로 구성해서 산술 오류 가능성을 낮춰
                - 문제는 명확하고 풀이 가능해야 함
                - %s 수준에 맞는 난이도로 출제
                - 정답과 풀이가 수학적으로 정확해야 함 (계산 단계를 하나씩 직접 검산하면서 작성하고,
                  answer 필드는 explanation에서 구한 최종 값과 정확히 일치해야 함)
                - explanation은 절대 비워두지 말고, 배열이 아닌 하나의 문자열로
                  최소 2단계 이상 풀이 과정을 작성해야 함
                - x^2-5x+6=0처럼 교과서에서 가장 흔하게 쓰이는 전형적인 예시는 피하고,
                  매번 다른 숫자·상황으로 새로운 문제를 만들어줘
                """.formatted(grade, unit, difficulty, type, seed, unit, grade);

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("prompt", prompt);
        requestBody.put("stream", false);
        requestBody.put("format", "json");
        requestBody.put("think", false);
        requestBody.put("options", Map.of("temperature", 0.9));

        try {
            String rawResponse = restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            String responseText = objectMapper.readTree(rawResponse).path("response").asText();
            JsonNode problemJson = objectMapper.readTree(responseText);

            Map<String, String> result = new LinkedHashMap<>();
            result.put("title", problemJson.path("title").asText(null));
            result.put("content", problemJson.path("content").asText(null));
            result.put("answer", problemJson.path("answer").asText(null));
            result.put("explanation", textOrJoinedArray(problemJson.path("explanation")));
            return result;
        } catch (Exception e) {
            log.warn("Ollama 문제 생성 실패: {}", e.getMessage());
            return null;
        }
    }

    private String textOrJoinedArray(JsonNode node) {
        if (node.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode item : node) {
                if (!sb.isEmpty()) {
                    sb.append("\n");
                }
                sb.append(item.asText(""));
            }
            return sb.toString();
        }
        return node.asText(null);
    }

    public String extractTextFromImage(MultipartFile imageFile) {
        String prompt = """
                이 이미지에 있는 텍스트를 그대로 추출해줘.
                수식은 LaTeX 형식으로 변환해줘.
                예: x제곱 + 2x + 1 = 0 → $x^2 + 2x + 1 = 0$
                한글 텍스트는 그대로 출력해줘.
                텍스트만 출력하고 다른 설명은 하지마.
                """;

        try {
            String base64Image = Base64.getEncoder().encodeToString(imageFile.getBytes());

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", visionModel);
            requestBody.put("prompt", prompt);
            requestBody.put("images", List.of(base64Image));
            requestBody.put("stream", false);
            requestBody.put("think", false);

            String rawResponse = restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            String text = objectMapper.readTree(rawResponse).path("response").asText();
            return text.isBlank() ? null : text.trim();
        } catch (Exception e) {
            log.warn("Ollama OCR 실패: {}", e.getMessage());
            return null;
        }
    }
}
