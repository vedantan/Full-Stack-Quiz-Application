package com.vedant.quizService.Dto;

/** A page of the leaderboard plus the logged-in user's own entry (so "my rank" works on any page). */
public class LeaderboardResponse {

    private PageDto<LeaderboardDto> page;
    /** null if the user is not on this leaderboard */
    private LeaderboardDto me;
    /** null for the overall leaderboard, else the quiz it is for */
    private Integer quizId;

    public LeaderboardResponse() {
    }

    public LeaderboardResponse(PageDto<LeaderboardDto> page, LeaderboardDto me, Integer quizId) {
        this.page = page;
        this.me = me;
        this.quizId = quizId;
    }

    public PageDto<LeaderboardDto> getPage() { return page; }
    public void setPage(PageDto<LeaderboardDto> page) { this.page = page; }
    public LeaderboardDto getMe() { return me; }
    public void setMe(LeaderboardDto me) { this.me = me; }
    public Integer getQuizId() { return quizId; }
    public void setQuizId(Integer quizId) { this.quizId = quizId; }
}
