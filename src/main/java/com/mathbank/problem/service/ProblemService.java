package com.mathbank.problem.service;

import com.mathbank.auth.domain.Member;
import com.mathbank.auth.mapper.MemberMapper;
import com.mathbank.common.exception.ResourceNotFoundException;
import com.mathbank.common.service.OllamaService;
import com.mathbank.common.util.PageInfo;
import com.mathbank.problem.domain.Problem;
import com.mathbank.problem.domain.Tag;
import com.mathbank.problem.dto.GenerateProblemDto;
import com.mathbank.problem.dto.GeneratedProblemDto;
import com.mathbank.problem.dto.ProblemDetailDto;
import com.mathbank.problem.dto.ProblemFormDto;
import com.mathbank.problem.dto.ProblemListDto;
import com.mathbank.problem.dto.ProblemSearchDto;
import com.mathbank.problem.mapper.ProblemMapper;
import com.mathbank.problem.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProblemService {

    private final ProblemMapper problemMapper;
    private final TagMapper tagMapper;
    private final ImageStorageService imageStorageService;
    private final OllamaService ollamaService;
    private final MemberMapper memberMapper;

    public Map<String, Object> getProblemList(ProblemSearchDto searchDto) {
        List<ProblemListDto> problems = problemMapper.search(searchDto);
        int totalCount = problemMapper.countSearch(searchDto);
        PageInfo pageInfo = new PageInfo(searchDto.getPage(), searchDto.getSize(), totalCount);

        Map<String, Object> result = new HashMap<>();
        result.put("problems", problems);
        result.put("pageInfo", pageInfo);
        result.put("searchDto", searchDto);
        return result;
    }

    public ProblemDetailDto getProblemDetail(Long id) {
        ProblemDetailDto detail = problemMapper.findDetailById(id);
        if (detail == null) {
            throw new ResourceNotFoundException("문제를 찾을 수 없습니다: " + id);
        }
        return detail;
    }

    private void validateSingleUnitTag(List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) return;
        Set<Long> unitTagIds = tagMapper.findByType("UNIT").stream()
                .map(tag -> tag.getId()).collect(Collectors.toSet());
        long unitCount = tagIds.stream().filter(unitTagIds::contains).count();
        if (unitCount > 1) {
            throw new IllegalArgumentException("대단원 태그는 하나만 선택할 수 있습니다.");
        }
    }

    @Transactional
    public void createProblem(ProblemFormDto dto, Long memberId) {
        validateSingleUnitTag(dto.getTagIds());
        String imagePath = (dto.getImage() != null && !dto.getImage().isEmpty())
                ? imageStorageService.store(dto.getImage())
                : null;
        Problem problem = Problem.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .imagePath(imagePath)
                .answer(dto.getAnswer())
                .explanation(dto.getExplanation())
                .createdBy(memberId)
                .build();
        problemMapper.insert(problem);
        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            problemMapper.insertTags(problem.getId(), dto.getTagIds());
        }
    }

    @Transactional
    public void updateProblem(Long id, ProblemFormDto dto) {
        validateSingleUnitTag(dto.getTagIds());
        Problem problem = problemMapper.findById(id);
        if (problem == null) {
            throw new ResourceNotFoundException("문제를 찾을 수 없습니다: " + id);
        }
        problem.setTitle(dto.getTitle());
        problem.setContent(dto.getContent());
        problem.setAnswer(dto.getAnswer());
        problem.setExplanation(dto.getExplanation());

        if (dto.getImage() != null && !dto.getImage().isEmpty()) {
            imageStorageService.delete(problem.getImagePath());
            problem.setImagePath(imageStorageService.store(dto.getImage()));
        } else if (dto.isRemoveImage()) {
            imageStorageService.delete(problem.getImagePath());
            problem.setImagePath(null);
        }

        problemMapper.update(problem);

        problemMapper.deleteTagsByProblemId(id);
        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            problemMapper.insertTags(id, dto.getTagIds());
        }
    }

    @Transactional
    public void deleteProblem(Long id) {
        Problem problem = problemMapper.findById(id);
        if (problem != null) {
            imageStorageService.delete(problem.getImagePath());
        }
        problemMapper.deleteById(id);
    }

    public GeneratedProblemDto generateProblem(GenerateProblemDto dto) {
        Tag gradeTag = tagMapper.findById(dto.getGradeTagId());
        Tag unitTag = tagMapper.findById(dto.getUnitTagId());
        Tag difficultyTag = tagMapper.findById(dto.getDifficultyTagId());
        Tag typeTag = tagMapper.findById(dto.getTypeTagId());

        Map<String, String> generated = ollamaService.generateProblem(
                gradeTag.getTagValue(), unitTag.getTagValue(),
                difficultyTag.getTagValue(), typeTag.getTagValue());
        if (generated == null) {
            throw new RuntimeException("문제 생성에 실패했습니다.");
        }

        GeneratedProblemDto result = new GeneratedProblemDto();
        result.setTitle(generated.get("title"));
        result.setContent(generated.get("content"));
        result.setAnswer(generated.get("answer"));
        result.setExplanation(generated.get("explanation"));
        result.setGradeTagId(dto.getGradeTagId());
        result.setUnitTagId(dto.getUnitTagId());
        result.setDifficultyTagId(dto.getDifficultyTagId());
        result.setTypeTagId(dto.getTypeTagId());
        result.setGradeName(gradeTag.getTagValue());
        result.setUnitName(unitTag.getTagValue());
        result.setDifficultyName(difficultyTag.getTagValue());
        result.setTypeName(typeTag.getTagValue());
        return result;
    }

    @Transactional
    public void saveGeneratedProblem(GeneratedProblemDto dto, String username) {
        Member member = memberMapper.findByUsername(username);
        Problem problem = Problem.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .answer(dto.getAnswer())
                .explanation(dto.getExplanation())
                .createdBy(member.getId())
                .build();
        problemMapper.insert(problem);
        problemMapper.insertTags(problem.getId(), List.of(
                dto.getGradeTagId(), dto.getUnitTagId(), dto.getDifficultyTagId(), dto.getTypeTagId()));
    }
}
