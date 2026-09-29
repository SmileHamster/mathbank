package com.mathbank.problem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GeneratedProblemDto {
    @NotBlank
    private String title;

    @NotBlank
    private String content;

    @NotBlank
    private String answer;

    private String explanation;

    @NotNull
    private Long gradeTagId;

    @NotNull
    private Long unitTagId;

    @NotNull
    private Long difficultyTagId;

    @NotNull
    private Long typeTagId;

    // 미리보기 화면 표시용 (저장 로직에는 사용하지 않음)
    private String gradeName;
    private String unitName;
    private String difficultyName;
    private String typeName;
}
