package com.vedant.quizService.controller;

import com.vedant.quizService.Dto.LeaderboardResponse;
import com.vedant.quizService.Dto.PageDto;
import com.vedant.quizService.Dto.QuizSummaryDto;
import com.vedant.quizService.Dto.SubmitResultDto;
import com.vedant.quizService.entity.Quiz;
import com.vedant.quizService.entity.QuizDto;
import com.vedant.quizService.entity.QuizQuestionDTO;
import com.vedant.quizService.entity.QuizResponseDto;
import com.vedant.quizService.service.QuizResultService;
import com.vedant.quizService.service.QuizService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    /** Set by the API Gateway from the validated JWT. */
    private static final String USER_HEADER = "X-User";
    private static final String ROLE_HEADER = "X-Role";

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizResultService quizResultService;

    @GetMapping("getAllId")
    public List<Integer> allQuizIds(){
        return quizService.getAllQuizIds();
    }

    /** Quizzes (title, category, number of questions), newest first, paged; optional ?category= filter. */
    @GetMapping("/all")
    public PageDto<QuizSummaryDto> allQuizzes(@RequestParam(required = false) String category,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return quizResultService.quizzes(category, page, size);
    }

    /** Categories that have at least one quiz. */
    @GetMapping("/categories")
    public List<String> quizCategories() {
        return quizResultService.quizCategories();
    }

    @PostMapping("/create")
    public ResponseEntity<Quiz> quiz(@RequestBody QuizDto quizdto){
        int numQ = quizdto.getNumQuestion() == null ? 0 : quizdto.getNumQuestion();
        return quizService.createQuiz(quizdto.getCategoryName(), numQ, quizdto.getTitle());
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<List<QuizQuestionDTO>> getQuestion(@PathVariable Integer id){
        return quizService.getQuizQuestion(id);
    }

    /**
     * Scores the answers, saves the attempt for the logged-in user and returns the result
     * with a per-question review. Body: [{ "id": 4, "response": "extends" }, ...]
     */
    @PostMapping("/submit/{id}")
    public ResponseEntity<SubmitResultDto> submitQuiz(@PathVariable Integer id,
                                                      @RequestHeader(value = USER_HEADER, required = false) String username,
                                                      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                      @RequestBody List<QuizResponseDto> responses){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizResultService.submit(id, username, idempotencyKey, responses));
    }

    /** The logged-in user's attempts, newest first, paged. */
    @GetMapping("/my-results")
    public PageDto<SubmitResultDto> myResults(@RequestHeader(value = USER_HEADER, required = false) String username,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return quizResultService.history(username, page, size);
    }

    /** Per-question review of one of the user's attempts. */
    @GetMapping("/results/{resultId}/review")
    public SubmitResultDto review(@PathVariable Long resultId,
                                  @RequestHeader(value = USER_HEADER, required = false) String username,
                                  @RequestHeader(value = ROLE_HEADER, required = false) String role) {
        return quizResultService.review(resultId, username, "ROLE_ADMIN".equals(role));
    }

    /** Ranked by best score per quiz, paged, with the caller's own entry; ?quizId= for one quiz. */
    @GetMapping("/leaderboard")
    public LeaderboardResponse getLeaderboard(@RequestParam(required = false) Integer quizId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size,
                                              @RequestHeader(value = USER_HEADER, required = false) String username) {
        return quizResultService.leaderboard(quizId, username, page, size);
    }
}
