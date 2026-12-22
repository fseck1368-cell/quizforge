package com.quizforge.repository;

import com.quizforge.model.QuizAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizAssignmentRepository extends JpaRepository<QuizAssignment, Long> {

    List<QuizAssignment> findByStudentUsername(String studentUsername);

    List<QuizAssignment> findByStudentEmail(String studentEmail);

    List<QuizAssignment> findByQuizId(Long quizId);

    @Query("SELECT DISTINCT a.quiz.id FROM QuizAssignment a WHERE a.studentUsername = :username OR a.studentEmail = :email")
    List<Long> findQuizIdsByStudentUsernameOrEmail(String username, String email);
}
