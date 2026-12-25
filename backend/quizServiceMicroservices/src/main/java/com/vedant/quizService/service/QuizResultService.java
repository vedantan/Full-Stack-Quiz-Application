package com.vedant.quizService.service;

import com.vedant.quizService.Dto.*;
import com.vedant.quizService.dao.QuizDao;
import com.vedant.quizService.dao.QuizResultDao;
import com.vedant.quizService.entity.Quiz;
import com.vedant.quizService.entity.QuizResponseDto;
import com.vedant.quizService.entity.QuizResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

/**
 * Submitting a quiz (scoring, saving, answer review), the leaderboard, attempt history and the quiz list.
 * The answer key comes from QuizService.getAnswerKey (retry + circuit breaker); scoring is done here, and
 * the remote call is kept apart from saving so a retried call can never save a result twice.
 */
@Service
public class QuizResultService {

    public static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private QuizDao quizDao;

    @Autowired
    private QuizResultDao quizResultDao;

    @Autowired
    private QuizService quizService;

    // ------------------------------------------------------------------ submit + review

    /**
     * Scores the answers, saves the attempt with the answers given, and returns the result with a review.
     * With an idempotency key, the same submit sent again (double click, network retry) returns the
     * attempt saved the first time instead of saving a second one.
     */
    public SubmitResultDto submit(Integer quizId, String username, String idempotencyKey, List<QuizResponseDto> responses) {
        requireUser(username);
        String key = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();
        if (key != null && key.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key is too long");
        }
        if (key != null) {
            Optional<QuizResult> existing = quizResultDao.findByUsernameAndIdempotencyKey(username, key);
            if (existing.isPresent()) {
                return replay(existing.get(), quizId);
            }
        }
        Quiz quiz = findQuiz(quizId);
        List<Integer> questionIds = questionIds(quiz);
        Set<Integer> allowed = new HashSet<>(questionIds);

        // Only answers to this quiz's questions count, and each question only once (first answer wins).
        Map<Integer, String> answers = new LinkedHashMap<>();
        if (responses != null) {
            for (QuizResponseDto r : responses) {
                if (r != null && r.getId() != null && allowed.contains(r.getId())
                        && r.getResponse() != null && !r.getResponse().isBlank()) {
                    answers.putIfAbsent(r.getId(), r.getResponse().trim());
                }
            }
        }

        List<AnswerKeyDto> answerKey = questionIds.isEmpty() ? List.of() : quizService.getAnswerKey(questionIds);
        List<ReviewItemDto> review = buildReview(answerKey, answers);
        int score = (int) review.stream().filter(ReviewItemDto::isCorrect).count();

        QuizResult result = new QuizResult(username, quizId, quiz.getTitle(), score, questionIds.size(), Instant.now());
        result.setIdempotencyKey(key);
        result.setAnswers(new HashMap<>(answers));
        try {
            SubmitResultDto dto = toDto(quizResultDao.saveAndFlush(result));
            dto.setReview(review);
            return dto;
        } catch (DataIntegrityViolationException e) {
            // the same submit arrived twice at the same time and the other one was saved first
            if (key != null) {
                Optional<QuizResult> existing = quizResultDao.findByUsernameAndIdempotencyKey(username, key);
                if (existing.isPresent()) {
                    return replay(existing.get(), quizId);
                }
            }
            throw e;
        }
    }

    /** Review of a saved attempt. Only its owner (or an admin) may see it. */
    public SubmitResultDto review(Long resultId, String username, boolean admin) {
        requireUser(username);
        QuizResult result = quizResultDao.findById(resultId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Result not found"));
        if (!admin && !result.getUsername().equals(username)) {
            // 404 rather than 403: do not reveal that someone else's attempt exists
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Result not found");
        }
        return withReview(result);
    }

    private SubmitResultDto replay(QuizResult existing, Integer quizId) {
        if (!existing.getQuizId().equals(quizId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This Idempotency-Key was already used for a different quiz");
        }
        return withReview(existing);
    }

    private SubmitResultDto withReview(QuizResult result) {
        Map<Integer, String> answers = result.getAnswers() == null ? Map.of() : result.getAnswers();
        // the quiz's questions in quiz order; if the quiz was deleted, fall back to the answered ones
        List<Integer> ids = quizDao.findById(result.getQuizId()).map(this::questionIds)
                .orElse(new ArrayList<>(answers.keySet()));
        List<AnswerKeyDto> answerKey = ids.isEmpty() ? List.of() : quizService.getAnswerKey(ids);
        SubmitResultDto dto = toDto(result);
        dto.setReview(buildReview(answerKey, answers));
        return dto;
    }

    private static List<ReviewItemDto> buildReview(List<AnswerKeyDto> answerKey, Map<Integer, String> answers) {
        List<ReviewItemDto> review = new ArrayList<>();
        for (AnswerKeyDto q : answerKey) {
            String yours = answers.get(q.getId());
            String right = q.getRightAnswer() == null ? null : q.getRightAnswer().trim();
            boolean correct = yours != null && yours.equals(right);
            List<String> options = new ArrayList<>();
            for (String o : new String[]{q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4()}) {
                if (o != null && !o.isBlank()) options.add(o);
            }
            review.add(new ReviewItemDto(q.getId(), q.getQuestionTitle(), options, yours, right, correct));
        }
        return review;
    }

    // ------------------------------------------------------------------ history

    /** The user's attempts, newest first, one page at a time (without the per-question review). */
    public PageDto<SubmitResultDto> history(String username, int page, int size) {
        requireUser(username);
        return PageDto.of(quizResultDao.findByUsername(username,
                pageRequest(page, size, Sort.by(Sort.Direction.DESC, "submittedAt"))), this::toDto);
    }

    // ------------------------------------------------------------------ leaderboard

    /**
     * Users ranked by the sum of their best score per quiz (replays do not add up), one page at a time,
     * plus the caller's own entry. With quizId: the ranking of that one quiz.
     * On the overall board, registered users who have not played yet follow with 0 points
     * (left out if the auth service is down, via its fallback).
     */
    public LeaderboardResponse leaderboard(Integer quizId, String username, int page, int size) {
        pageRequest(page, size, Sort.unsorted()); // validates page/size
        if (quizId != null) {
            findQuiz(quizId);
        }
        List<Object[]> rows = quizId == null ? quizResultDao.bestScoresByUser() : quizResultDao.bestScoresForQuiz(quizId);

        List<LeaderboardDto> board = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int position = 0;
        int rank = 0;
        Long previousScore = null;
        for (Object[] row : rows) {
            String name = (String) row[0];
            long score = num(row[1]);
            position++;
            if (previousScore == null || score != previousScore) {
                rank = position;           // competition ranking: 1, 2, 2, 4
                previousScore = score;
            }
            board.add(new LeaderboardDto(rank, name, (int) score, (int) num(row[2]), (int) num(row[3]), (int) num(row[4])));
            seen.add(name);
        }

        if (quizId == null) {
            int zeroRank = (previousScore != null && previousScore == 0) ? rank : position + 1;
            for (UserDto user : quizService.getUsers()) {
                if (user.getUsername() != null && seen.add(user.getUsername())) {
                    board.add(new LeaderboardDto(zeroRank, user.getUsername(), 0, 0, 0, 0));
                }
            }
        }

        LeaderboardDto me = username == null ? null
                : board.stream().filter(e -> username.equals(e.getUsername())).findFirst().orElse(null);
        return new LeaderboardResponse(PageDto.slice(board, page, size), me, quizId);
    }

    // ------------------------------------------------------------------ quizzes + categories

    /** Quizzes for the "choose a quiz" list, newest first, optionally of one category. */
    public PageDto<QuizSummaryDto> quizzes(String category, int page, int size) {
        Pageable pageable = pageRequest(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var result = (category == null || category.isBlank())
                ? quizDao.findAll(pageable)
                : quizDao.findByCategoryIgnoreCase(category.trim(), pageable);
        return PageDto.of(result, q -> new QuizSummaryDto(q.getId(), q.getTitle(), questionIds(q).size(),
                q.getCategory(), q.getCreatedAt()));
    }

    /** Categories that have at least one quiz. */
    public List<String> quizCategories() {
        return quizDao.findDistinctCategories();
    }

    // ------------------------------------------------------------------ helpers

    private Quiz findQuiz(Integer quizId) {
        return quizDao.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz " + quizId + " not found"));
    }

    private List<Integer> questionIds(Quiz quiz) {
        return quiz.getQuestionsIds() == null ? List.of() : quiz.getQuestionsIds();
    }

    private static void requireUser(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required");
        }
    }

    private static PageRequest pageRequest(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "page must be >= 0 and size between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }

    private static long num(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }

    private SubmitResultDto toDto(QuizResult r) {
        return new SubmitResultDto(r.getId(), r.getQuizId(), r.getQuizTitle(), r.getScore(), r.getTotal(), r.getSubmittedAt());
    }
}
