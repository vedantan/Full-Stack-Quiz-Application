package com.vedant.quizService.dao;

import com.vedant.quizService.entity.QuizResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizResultDao extends JpaRepository<QuizResult, Long> {

    Page<QuizResult> findByUsername(String username, Pageable pageable);

    Optional<QuizResult> findByUsernameAndIdempotencyKey(String username, String idempotencyKey);

    /**
     * Overall leaderboard, one row per user: [username, score, totalQuestions, attempts, quizzesPlayed].
     * Score = sum of the user's BEST score per quiz, so replaying a quiz can raise your score for that
     * quiz but never adds it twice. Order: score desc, then fewer questions (better accuracy), then name.
     */
    @Query(value = """
            SELECT t.username,
                   SUM(t.best)     AS score,
                   SUM(t.total)    AS total_questions,
                   SUM(t.attempts) AS attempts,
                   COUNT(*)        AS quizzes_played
            FROM (SELECT r.username, r.quiz_id,
                         MAX(r.score) AS best, MAX(r.total) AS total, COUNT(*) AS attempts
                  FROM quiz_result r
                  GROUP BY r.username, r.quiz_id) t
            GROUP BY t.username
            ORDER BY score DESC, total_questions ASC, t.username ASC
            """, nativeQuery = true)
    List<Object[]> bestScoresByUser();

    /** Leaderboard of one quiz: [username, best score, total, attempts, 1]. */
    @Query(value = """
            SELECT r.username, MAX(r.score) AS score, MAX(r.total) AS total_questions,
                   COUNT(*) AS attempts, 1 AS quizzes_played
            FROM quiz_result r
            WHERE r.quiz_id = :quizId
            GROUP BY r.username
            ORDER BY score DESC, r.username ASC
            """, nativeQuery = true)
    List<Object[]> bestScoresForQuiz(@Param("quizId") Integer quizId);
}
