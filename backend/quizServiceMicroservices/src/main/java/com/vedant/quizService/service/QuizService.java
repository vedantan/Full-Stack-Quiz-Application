package com.vedant.quizService.service;


import com.vedant.quizService.Dto.AnswerKeyDto;
import com.vedant.quizService.Dto.UserDto;
import com.vedant.quizService.dao.QuizDao;

import com.vedant.quizService.entity.Quiz;
import com.vedant.quizService.entity.QuizQuestionDTO;
import com.vedant.quizService.entity.QuizResponseDto;
import com.vedant.quizService.exception.ServiceUnavailableException;
import com.vedant.quizService.feign.AuthClient;
import com.vedant.quizService.feign.QuizInterface;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/*
 * Resilience: every call to another service goes through Retry -> CircuitBreaker -> Feign.
 * Resilience4j runs Retry outside CircuitBreaker, so a failing call is retried a few times,
 * every attempt is counted by the breaker, and once the breaker opens calls fail at once
 * (CallNotPermittedException is not retried). The fallback is declared on @Retry only,
 * so it runs after the retries are used up, not after the first failure.
 */
@Service
public class QuizService {

    private static final Logger log = LoggerFactory.getLogger(QuizService.class);
    private static final String QUESTION_SERVICE = "questionService";
    private static final String AUTH_SERVICE = "authService";

    @Autowired
    private QuizDao quizDao;

    @Autowired
    private QuizInterface quizInterface;

    @Autowired
    private AuthClient authClient;

    private static final int MAX_QUESTIONS_PER_QUIZ = 50;

    /**
     * Creates a quiz from random questions of a category. Fails with 400 if the input is invalid or the
     * category has no questions. If the category has fewer questions than asked, the quiz is created with
     * what exists; the response's questionsIds tells the caller how many it got.
     */
    @Retry(name = QUESTION_SERVICE, fallbackMethod = "createQuizFallback")
    @CircuitBreaker(name = QUESTION_SERVICE)
    public ResponseEntity<Quiz> createQuiz(String category, int numQ, String title) {

        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quiz title is required");
        }
        if (category == null || category.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is required");
        }
        if (numQ < 1 || numQ > MAX_QUESTIONS_PER_QUIZ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Number of questions must be between 1 and " + MAX_QUESTIONS_PER_QUIZ);
        }

        List<Integer> questions = quizInterface.getQuestionforQuiz(category.trim(), numQ).getBody();
        if (questions == null) {
            throw new ServiceUnavailableException("Question service returned no response", null);
        }
        if (questions.isEmpty()) {
            // never save a quiz without questions
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No questions found for category '" + category.trim() + "'");
        }
        Quiz quiz = new Quiz();
        quiz.setTitle(title.trim());
        quiz.setCategory(category.trim());
        quiz.setCreatedAt(java.time.Instant.now());
        quiz.setQuestionsIds(questions);
        quizDao.save(quiz);

        return new ResponseEntity<>(quiz, HttpStatus.CREATED);


    }

    @Retry(name = QUESTION_SERVICE, fallbackMethod = "getQuizQuestionFallback")
    @CircuitBreaker(name = QUESTION_SERVICE)
    public ResponseEntity<List<QuizQuestionDTO>> getQuizQuestion(Integer id) {

       Quiz quiz = quizDao.findById(id)
               .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz " + id + " not found"));
       List<Integer> questionIds = quiz.getQuestionsIds();
       List<QuizQuestionDTO> questions = quizInterface.getQuestionsfromId(questionIds).getBody();

        return ResponseEntity.ok(questions);
    }

    /**
     * Questions with their right answers, used to score a submit and to build the answer review.
     * Read-only, so it is safe to retry.
     */
    @Retry(name = "questionScore", fallbackMethod = "getAnswerKeyFallback")
    @CircuitBreaker(name = QUESTION_SERVICE)
    public List<AnswerKeyDto> getAnswerKey(List<Integer> questionIds) {
        List<AnswerKeyDto> key = quizInterface.getAnswerKey(questionIds);
        return key == null ? List.of() : key;
    }

    /** Leaderboard users. If the auth service is down the leaderboard is shown empty instead of failing. */
    @Retry(name = AUTH_SERVICE, fallbackMethod = "getUsersFallback")
    @CircuitBreaker(name = AUTH_SERVICE)
    public List<UserDto> getUsers() {
        return authClient.getUsers();
    }

    public List<Integer> getAllQuizIds() {
        return quizDao.findAll()
                .stream().map(quiz -> quiz.getId()).toList();
    }

    // ---------------------------------------------------------------- fallbacks

    private ResponseEntity<Quiz> createQuizFallback(String category, int numQ, String title, Throwable t) {
        rethrowIfNotOutage(t);
        log.warn("createQuiz fallback (category={}): {}", category, t.toString());
        throw new ServiceUnavailableException(
                "Question service is unavailable, so the quiz could not be created. Please try again shortly.", t);
    }

    private ResponseEntity<List<QuizQuestionDTO>> getQuizQuestionFallback(Integer id, Throwable t) {
        rethrowIfNotOutage(t);
        log.warn("getQuizQuestion fallback (quizId={}): {}", id, t.toString());
        throw new ServiceUnavailableException(
                "Question service is unavailable, so the quiz questions could not be loaded. Please try again shortly.", t);
    }

    private List<AnswerKeyDto> getAnswerKeyFallback(List<Integer> questionIds, Throwable t) {
        rethrowIfNotOutage(t);
        log.warn("getAnswerKey fallback ({} questions): {}", questionIds == null ? 0 : questionIds.size(), t.toString());
        // never return a made-up score
        throw new ServiceUnavailableException(
                "Scoring is temporarily unavailable. Your answers were not scored; please submit again shortly.", t);
    }

    private List<UserDto> getUsersFallback(Throwable t) {
        rethrowIfNotOutage(t);
        log.warn("getUsers fallback, returning empty leaderboard: {}", t.toString());
        return List.of();
    }

    /** Errors that are not an outage (4xx, quiz not found) keep their own meaning instead of becoming 503. */
    private static void rethrowIfNotOutage(Throwable t) {
        if (t instanceof FeignException.FeignClientException e) throw e;
        if (t instanceof ResponseStatusException e) throw e;
    }
}
