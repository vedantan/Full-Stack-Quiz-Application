package com.vedant.quizService.entity;

import jakarta.persistence.*;

import java.time.Instant;

/** One attempt of one quiz by one user. The leaderboard is built from these rows. */
@Entity
@Table(name = "quiz_result", indexes = {
        @Index(name = "idx_quiz_result_username", columnList = "username"),
        @Index(name = "idx_quiz_result_quiz_id", columnList = "quizId")
}, uniqueConstraints = {
        // one saved attempt per submit, however many times the same submit is retried
        @UniqueConstraint(name = "uk_quiz_result_user_idem_key", columnNames = {"username", "idempotencyKey"})
})
public class QuizResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private Integer quizId;

    private String quizTitle;

    @Column(nullable = false)
    private int score;

    /** Number of questions in the quiz at the time of the attempt. */
    @Column(nullable = false)
    private int total;

    @Column(nullable = false)
    private Instant submittedAt;

    /** Idempotency-Key the client sent with the submit (null for old rows / clients that send none). */
    @Column(length = 100)
    private String idempotencyKey;

    /** The user's answers: question id -> chosen option. Kept so the attempt can be reviewed later. */
    @ElementCollection
    @CollectionTable(name = "quiz_result_answer", joinColumns = @JoinColumn(name = "result_id"))
    @MapKeyColumn(name = "question_id")
    @Column(name = "answer", length = 1000)
    private java.util.Map<Integer, String> answers = new java.util.HashMap<>();

    public java.util.Map<Integer, String> getAnswers() { return answers; }
    public void setAnswers(java.util.Map<Integer, String> answers) { this.answers = answers; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public QuizResult() {
    }

    public QuizResult(String username, Integer quizId, String quizTitle, int score, int total, Instant submittedAt) {
        this.username = username;
        this.quizId = quizId;
        this.quizTitle = quizTitle;
        this.score = score;
        this.total = total;
        this.submittedAt = submittedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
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
