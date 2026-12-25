package com.vedant.quizService.Dto;

public class LeaderboardDto {

    /** Competition ranking: equal scores share a rank (1, 2, 2, 4). */
    private int rank;
    private String username;
    /** Sum of the user's BEST score of each quiz (replaying a quiz does not add up). */
    private int score;
    /** Sum of questions over all attempts, so the UI can show score / totalQuestions. */
    private int totalQuestions;
    private int attempts;
    /** Number of different quizzes played; only the best attempt of each counts toward score. */
    private int quizzesPlayed;

    public LeaderboardDto() {
    }

    public LeaderboardDto(int rank, String username, int score, int totalQuestions, int attempts, int quizzesPlayed) {
        this(rank, username, score, totalQuestions, attempts);
        this.quizzesPlayed = quizzesPlayed;
    }

    public int getQuizzesPlayed() { return quizzesPlayed; }
    public void setQuizzesPlayed(int quizzesPlayed) { this.quizzesPlayed = quizzesPlayed; }

    public LeaderboardDto(int rank, String username, int score) {
        this(rank, username, score, 0, 0);
    }

    public LeaderboardDto(int rank, String username, int score, int totalQuestions, int attempts) {
        this.rank = rank;
        this.username = username;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.attempts = attempts;
    }

    public int getRank() { return rank; }
    public void setRank(int rank) { this.rank = rank; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
}
