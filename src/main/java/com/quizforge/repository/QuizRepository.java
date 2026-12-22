package com.quizforge.repository;

import com.quizforge.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {

    List<Quiz> findBySubjectContainingIgnoreCase(String subject);

    List<Quiz> findAllByOrderByCreatedAtDesc();

    Optional<Quiz> findByShareToken(String shareToken);

    List<Quiz> findByCreatedByOrderByCreatedAtDesc(String createdBy);
}
