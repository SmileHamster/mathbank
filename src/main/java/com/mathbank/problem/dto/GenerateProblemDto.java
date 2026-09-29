package com.mathbank.problem.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class GenerateProblemDto {
    @NotNull(message = "학년을 선택하세요.")
    private Long gradeTagId;

    @NotNull(message = "단원을 선택하세요.")
    private Long unitTagId;

    @NotNull(message = "난이도를 선택하세요.")
    private Long difficultyTagId;

    @NotNull(message = "유형을 선택하세요.")
    private Long typeTagId;
}
