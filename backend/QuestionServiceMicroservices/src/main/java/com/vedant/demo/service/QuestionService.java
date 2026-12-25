package com.vedant.demo.service;

import com.vedant.demo.dao.QuestionDao;
import com.vedant.demo.entity.PageDto;
import com.vedant.demo.entity.Question;
import com.vedant.demo.entity.QuestionAnswerDto;
import com.vedant.demo.entity.QuizQuestionDTO;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.vedant.demo.entity.QuizResponseDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class QuestionService {
    @Autowired
    private QuestionDao questionDao;
    public static final int MAX_PAGE_SIZE = 100;

    public PageDto<QuestionAnswerDto> getAllQuestions(int page, int size, boolean withAnswers) {
        return PageDto.of(questionDao.findAll(pageRequest(page, size)), q -> QuestionAnswerDto.from(q, withAnswers));
    }

    public PageDto<QuestionAnswerDto> getByCategory(String category, int page, int size, boolean withAnswers) {
        return PageDto.of(questionDao.findByCategoryIgnoreCase(category, pageRequest(page, size)),
                q -> QuestionAnswerDto.from(q, withAnswers));
    }

    public List<String> getCategories() {
        return questionDao.findDistinctCategories();
    }

    /** Questions with right answers, in the order of the ids; unknown ids are skipped. */
    public List<QuestionAnswerDto> getAnswerKey(List<Integer> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) return List.of();
        Map<Integer, Question> byId = new HashMap<>();
        questionDao.findAllById(questionIds.stream().filter(Objects::nonNull).toList())
                .forEach(q -> byId.put(q.getId(), q));
        return questionIds.stream().map(byId::get).filter(Objects::nonNull)
                .map(q -> QuestionAnswerDto.from(q, true)).toList();
    }

    private static PageRequest pageRequest(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "page must be >= 0 and size between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, Sort.by("id"));
    }

    public ResponseEntity<Question> addQuestion(Question q) {
        if (q.getCategory() != null) q.setCategory(q.getCategory().trim());
        Question savedQuestion = questionDao.save(q);
        URI location = URI.create("/questions/" + savedQuestion.getId());
        return ResponseEntity.created(location).body(savedQuestion);
    }

    public static final int MAX_QUESTIONS_PER_QUIZ = 50;

    /** Random question ids for a quiz. May return fewer than asked if the category is small (even none). */
    public ResponseEntity<List<Integer>> getQuestionForQuiz(String category, Integer noOfQues) {
        if (category == null || category.isBlank() || noOfQues == null
                || noOfQues < 1 || noOfQues > MAX_QUESTIONS_PER_QUIZ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Category is required and number of questions must be between 1 and " + MAX_QUESTIONS_PER_QUIZ);
        }
        List<Integer> q = questionDao.findRandomQuestions(category.trim(), noOfQues);
        return ResponseEntity.ok(q);
    }


    /** Questions for the given ids, in the same order. Ids that no longer exist are skipped instead of failing. */
    public ResponseEntity<List<QuizQuestionDTO>> getQuestionsFromId(List<Integer> questionIds) {
        List<QuizQuestionDTO> questionWrapper = new ArrayList<>();
        if (questionIds == null || questionIds.isEmpty()) {
            return ResponseEntity.ok(questionWrapper);
        }

        Map<Integer, Question> byId = new HashMap<>();
        questionDao.findAllById(questionIds.stream().filter(Objects::nonNull).toList())
                .forEach(q -> byId.put(q.getId(), q));
        List<Question> questions = questionIds.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .toList();

        for (Question q : questions){
            QuizQuestionDTO dto = new QuizQuestionDTO();
            dto.setId(q.getId());
            dto.setQuestionTitle(q.getQuestionTitle());
            dto.setOption1(q.getOption1());
            dto.setOption2(q.getOption2());
            dto.setOption3(q.getOption3());
            dto.setOption4(q.getOption4());

            questionWrapper.add(dto);
        }
        return new ResponseEntity<>(questionWrapper, HttpStatus.OK);
    }

    public ResponseEntity<Integer> getScore(List<QuizResponseDto> responses) {

        int right = 0;
        if (responses == null || responses.isEmpty()) {
            return ResponseEntity.ok(0);
        }

        // One query for all questions; unknown ids, empty answers and repeats of a question score nothing.
        List<Integer> ids = responses.stream()
                .filter(Objects::nonNull)
                .map(QuizResponseDto::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Integer, Question> byId = new HashMap<>();
        questionDao.findAllById(ids).forEach(q -> byId.put(q.getId(), q));

        Set<Integer> scored = new HashSet<>();
        for (QuizResponseDto resp : responses){
            if (resp == null || resp.getId() == null || resp.getResponse() == null) continue;
            Question q = byId.get(resp.getId());
            if (q == null || !scored.add(q.getId())) continue;
            if (resp.getResponse().trim().equals(q.getRightAnswer() == null ? null : q.getRightAnswer().trim())) {
                right++;
            }
        }
        return ResponseEntity.ok(right);

    }
}
