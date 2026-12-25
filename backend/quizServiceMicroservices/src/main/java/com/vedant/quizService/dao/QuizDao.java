package com.vedant.quizService.dao;

import com.vedant.quizService.entity.Quiz;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuizDao extends JpaRepository<Quiz,Integer> {

    @Query("SELECT q.id FROM Quiz q")
    List<Integer> findAllQuizIds();

    Page<Quiz> findByCategoryIgnoreCase(String category, Pageable pageable);

    @Query("select distinct q.category from Quiz q where q.category is not null order by q.category")
    List<String> findDistinctCategories();
}
