package com.vedant.quizService.Dto;

/** A quiz as shown in the "choose a quiz" list. */
public class QuizSummaryDto {

    private Integer id;
    private String title;
    private int questionCount;
    private String category;
    private java.time.Instant createdAt;

    public QuizSummaryDto() {
    }

    public QuizSummaryDto(Integer id, String title, int questionCount, String category, java.time.Instant createdAt) {
        this(id, title, questionCount);
        this.category = category;
        this.createdAt = createdAt;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public java.time.Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.Instant createdAt) { this.createdAt = createdAt; }

    public QuizSummaryDto(Integer id, String title, int questionCount) {
        this.id = id;
        this.title = title;
        this.questionCount = questionCount;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
}
