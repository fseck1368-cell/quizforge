package com.quizforge.service;

import com.quizforge.model.*;
import com.quizforge.repository.QuizRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuizDuplicationService {

    private final QuizRepository quizRepository;

    public QuizDuplicationService(QuizRepository quizRepository) {
        this.quizRepository = quizRepository;
    }

    @Transactional
    public Quiz duplicate(Long quizId) {
        Quiz original = quizRepository.findById(quizId)
                .orElseThrow(() -> new RuntimeException("Quiz introuvable"));

        Quiz copy = new Quiz();
        copy.setTitle(original.getTitle() + " (copie)");
        copy.setSubject(original.getSubject());
        copy.setDifficulty(original.getDifficulty());
        copy.setBloomLevel(original.getBloomLevel());
        copy.setTimeLimitMinutes(original.getTimeLimitMinutes());
        copy.setMaxAttempts(original.getMaxAttempts());
        copy.setShuffleQuestions(original.isShuffleQuestions());
        copy.setShuffleAnswers(original.isShuffleAnswers());

        for (Question originalQ : original.getQuestions()) {
            Question questionCopy = new Question();
            questionCopy.setText(originalQ.getText());
            questionCopy.setBloomLevel(originalQ.getBloomLevel());
            questionCopy.setPoints(originalQ.getPoints());
            questionCopy.setMultipleCorrect(originalQ.isMultipleCorrect());

            for (Answer originalA : originalQ.getAnswers()) {
                Answer answerCopy = new Answer();
                answerCopy.setText(originalA.getText());
                answerCopy.setCorrect(originalA.isCorrect());
                questionCopy.addAnswer(answerCopy);
            }
            copy.addQuestion(questionCopy);
        }

        return quizRepository.save(copy);
    }
}
