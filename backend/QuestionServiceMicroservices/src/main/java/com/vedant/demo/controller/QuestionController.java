package com.vedant.demo.controller;
import com.vedant.demo.entity.PageDto;
import com.vedant.demo.entity.Question;
import com.vedant.demo.entity.QuestionAnswerDto;
import com.vedant.demo.entity.QuizQuestionDTO;
import com.vedant.demo.entity.QuizResponseDto;
import com.vedant.demo.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("api/questions")
public class QuestionController {

    /** Set by the API Gateway from the verified JWT. */
    private static final String ROLE_HEADER = "X-Role";

    @Autowired
    private QuestionService questionService;

    /** Question bank, one page at a time. The right answer is only included for admins. */
    @GetMapping("/allQuestions")
    public PageDto<QuestionAnswerDto> getQuestions(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestHeader(value = ROLE_HEADER, required = false) String role){
        return questionService.getAllQuestions(page, size, isAdmin(role));
    }

    @GetMapping("/category/{category}")
    public PageDto<QuestionAnswerDto> getQuestionByCategory(@PathVariable String category,
                                                            @RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "10") int size,
                                                            @RequestHeader(value = ROLE_HEADER, required = false) String role){
        return questionService.getByCategory(category, page, size, isAdmin(role));
    }

    /** Distinct categories that have at least one question, sorted. */
    @GetMapping("/categories")
    public List<String> getCategories() {
        return questionService.getCategories();
    }

    @PostMapping("/addQuestion")
    public ResponseEntity<Question> addQuestion(@Valid @RequestBody Question q){
        return questionService.addQuestion(q);
    }


    @GetMapping("/generate")
    public ResponseEntity<List<Integer>> getQuestionforQuiz(
            @RequestParam String category , @RequestParam Integer noOfQues){

        return questionService.getQuestionForQuiz(category,noOfQues);
    }

    @PostMapping("/getQuestions")
    public ResponseEntity<List<QuizQuestionDTO>> getQuestionsfromId(@RequestBody List<Integer> questionIds){
        return questionService.getQuestionsFromId(questionIds);
    }


    @PostMapping("/getScore")
    public ResponseEntity<Integer> getScore(@RequestBody List<QuizResponseDto> responses){
        return questionService.getScore(responses);
    }

    /**
     * Questions with their right answers, for scoring and the answer review in the quiz service.
     * Internal: the API Gateway refuses /api/questions/internal/** so players cannot fetch answers.
     */
    @PostMapping("/internal/answerKey")
    public List<QuestionAnswerDto> getAnswerKey(@RequestBody List<Integer> questionIds) {
        return questionService.getAnswerKey(questionIds);
    }

    private static boolean isAdmin(String role) {
        return "ROLE_ADMIN".equals(role);
    }
}
