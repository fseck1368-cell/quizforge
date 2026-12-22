package com.quizforge.repository;

import com.quizforge.model.CheatingEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CheatingEventRepository extends JpaRepository<CheatingEvent, Long> {
    List<CheatingEvent> findByQuizIdAndStudentName(Long quizId, String studentName);
    List<CheatingEvent> findByQuizIdOrderByDetectedAtDesc(Long quizId);
}
