package com.quizforge.repository;

import com.quizforge.model.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByQuizIdOrderByCompletedAtDesc(Long quizId);

    @Query("SELECT AVG(a.score * 100.0 / a.totalQuestions) FROM QuizAttempt a WHERE a.quiz.id = :quizId")
    Double getAverageScoreByQuizId(Long quizId);

    @Query("SELECT COUNT(a) FROM QuizAttempt a WHERE a.quiz.id = :quizId")
    Long countAttemptsByQuizId(Long quizId);

    @Query("SELECT AVG(a.timeSpentSeconds) FROM QuizAttempt a WHERE a.quiz.id = :quizId")
    Double getAverageTimeByQuizId(Long quizId);

    List<QuizAttempt> findTop10ByOrderByCompletedAtDesc();

    List<QuizAttempt> findTop50ByOrderByCompletedAtDesc();

    List<QuizAttempt> findByQuizIdOrderByScoreDescTimeSpentSecondsAsc(Long quizId);

    List<QuizAttempt> findTop20ByOrderByScoreDesc();

    List<QuizAttempt> findByStudentNameOrderByCompletedAtDesc(String studentName);

    List<QuizAttempt> findByQuizIdAndStudentName(Long quizId, String studentName);

    List<QuizAttempt> findByUserIdOrderByCompletedAtDesc(Long userId);
}
