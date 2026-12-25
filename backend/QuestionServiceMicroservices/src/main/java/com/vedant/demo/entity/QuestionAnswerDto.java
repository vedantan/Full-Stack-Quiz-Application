package com.vedant.demo.entity;

/**
 * A question with its right answer. Used for the question bank (rightAnswer only filled for admins)
 * and, through the internal answer-key endpoint, for scoring and the review after a quiz.
 */
public class QuestionAnswerDto {

    private Integer id;
    private String questionTitle;
    private String option1;
    private String option2;
    private String option3;
    private String option4;
    private String rightAnswer;
    private String difficultylevel;
    private String category;

    public QuestionAnswerDto() {
    }

    public static QuestionAnswerDto from(Question q, boolean withAnswer) {
        QuestionAnswerDto d = new QuestionAnswerDto();
        d.id = q.getId();
        d.questionTitle = q.getQuestionTitle();
        d.option1 = q.getOption1();
        d.option2 = q.getOption2();
        d.option3 = q.getOption3();
        d.option4 = q.getOption4();
        d.rightAnswer = withAnswer ? q.getRightAnswer() : null;
        d.difficultylevel = q.getDifficultylevel();
        d.category = q.getCategory();
        return d;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getQuestionTitle() { return questionTitle; }
    public void setQuestionTitle(String questionTitle) { this.questionTitle = questionTitle; }
    public String getOption1() { return option1; }
    public void setOption1(String option1) { this.option1 = option1; }
    public String getOption2() { return option2; }
    public void setOption2(String option2) { this.option2 = option2; }
    public String getOption3() { return option3; }
    public void setOption3(String option3) { this.option3 = option3; }
    public String getOption4() { return option4; }
    public void setOption4(String option4) { this.option4 = option4; }
    public String getRightAnswer() { return rightAnswer; }
    public void setRightAnswer(String rightAnswer) { this.rightAnswer = rightAnswer; }
    public String getDifficultylevel() { return difficultylevel; }
    public void setDifficultylevel(String difficultylevel) { this.difficultylevel = difficultylevel; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
