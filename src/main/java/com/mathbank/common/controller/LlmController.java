package com.mathbank.common.controller;

import com.mathbank.common.response.ApiResponse;
import com.mathbank.common.service.OllamaService;
import com.mathbank.problem.domain.Problem;
import com.mathbank.problem.mapper.ProblemMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/llm")
@RequiredArgsConstructor
public class LlmController {

    private final OllamaService ollamaService;
    private final ProblemMapper problemMapper;

    @PostMapping("/suggest-tags")
    public ApiResponse<Map<String, String>> suggestTags(@RequestBody Map<String, String> request) {
        Map<String, String> tags = ollamaService.suggestTags(request.get("content"));
        if (tags == null) {
            return ApiResponse.error("AI 서비스 연결 실패");
        }
        return ApiResponse.success(tags);
    }

    @GetMapping(value = "/ask/{problemId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void ask(@PathVariable Long problemId,
                     @RequestParam String question,
                     HttpServletResponse response) {
        Problem problem = problemMapper.findById(problemId);
        if (problem == null) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return;
        }
        ollamaService.streamAnswer(problem.getContent(), problem.getAnswer(),
                problem.getExplanation(), question, response);
    }

    @PostMapping(value = "/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> ocr(@RequestParam("image") MultipartFile image) {
        String text = ollamaService.extractTextFromImage(image);
        if (text == null) {
            return ApiResponse.error("OCR 처리 실패");
        }
        return ApiResponse.success(text);
    }
}
