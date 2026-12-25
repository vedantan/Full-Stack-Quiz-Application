package com.vedant.quizService.Dto;

import java.time.Instant;

/** What the user gets back after submitting a quiz. Also used for the attempt history. */
public class SubmitResultDto {

    private Long resultId;
    private Integer quizId;
    private String quizTitle;
    private int score;
    private int total;
    private Instant submittedAt;
    /** Per-question review. Filled after a submit and by the review endpoint; null in history lists. */
    private java.util.List<ReviewItemDto> review;

    public SubmitResultDto() {
    }

    public java.util.List<ReviewItemDto> getReview() { return review; }
    public void setReview(java.util.List<ReviewItemDto> review) { this.review = review; }

    public SubmitResultDto(Long resultId, Integer quizId, String quizTitle, int score, int total, Instant submittedAt) {
        this.resultId = resultId;
        this.quizId = quizId;
        this.quizTitle = quizTitle;
        this.score = score;
        this.total = total;
        this.submittedAt = submittedAt;
    }

    public Long getResultId() { return resultId; }
    public void setResultId(Long resultId) { this.resultId = resultId; }
    public Integer getQuizId() { return quizId; }
    public void setQuizId(Integer quizId) { this.quizId = quizId; }
    public String getQuizTitle() { return quizTitle; }
    public void setQuizTitle(String quizTitle) { this.quizTitle = quizTitle; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
}
