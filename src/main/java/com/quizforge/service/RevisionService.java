package com.quizforge.service;

import com.quizforge.model.AttemptAnswer;
import com.quizforge.model.Question;
import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizAttemptRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RevisionService {

    private final QuizAttemptRepository attemptRepository;

    public RevisionService(QuizAttemptRepository attemptRepository) {
        this.attemptRepository = attemptRepository;
    }

    public List<Question> getFailedQuestions(Long quizId) {
        List<QuizAttempt> attempts = attemptRepository.findByQuizIdOrderByCompletedAtDesc(quizId);
        List<Question> failedQuestions = new ArrayList<>();

        for (QuizAttempt attempt : attempts) {
            for (AttemptAnswer aa : attempt.getAttemptAnswers()) {
                if (!aa.isCorrect() && !failedQuestions.contains(aa.getQuestion())) {
                    failedQuestions.add(aa.getQuestion());
                }
            }
        }

        return failedQuestions;
    }

    public List<Question> getFailedQuestionsForStudent(String studentName) {
        List<QuizAttempt> attempts = attemptRepository.findByStudentNameOrderByCompletedAtDesc(studentName);
        return attempts.stream()
                .flatMap(a -> a.getAttemptAnswers().stream())
                .filter(aa -> !aa.isCorrect())
                .map(AttemptAnswer::getQuestion)
                .distinct()
                .collect(Collectors.toList());
    }
}
