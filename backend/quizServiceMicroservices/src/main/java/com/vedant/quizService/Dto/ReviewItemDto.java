package com.vedant.quizService.Dto;

import java.util.List;

/** One question of a submitted attempt: what the user answered and what was right. */
public class ReviewItemDto {

    private Integer questionId;
    private String questionTitle;
    private List<String> options;
    /** null if the question was not answered */
    private String yourAnswer;
    private String rightAnswer;
    private boolean correct;

    public ReviewItemDto() {
    }

    public ReviewItemDto(Integer questionId, String questionTitle, List<String> options,
                         String yourAnswer, String rightAnswer, boolean correct) {
        this.questionId = questionId;
        this.questionTitle = questionTitle;
        this.options = options;
        this.yourAnswer = yourAnswer;
        this.rightAnswer = rightAnswer;
        this.correct = correct;
    }

    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }
    public String getQuestionTitle() { return questionTitle; }
    public void setQuestionTitle(String questionTitle) { this.questionTitle = questionTitle; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
    public String getYourAnswer() { return yourAnswer; }
    public void setYourAnswer(String yourAnswer) { this.yourAnswer = yourAnswer; }
    public String getRightAnswer() { return rightAnswer; }
    public void setRightAnswer(String rightAnswer) { this.rightAnswer = rightAnswer; }
    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
}
