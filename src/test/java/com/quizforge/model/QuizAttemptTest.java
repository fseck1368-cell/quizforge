package com.quizforge.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuizAttemptTest {

    @Test
    void getScorePercentage_shouldReturn100_whenPerfectScore() {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setScore(10);
        attempt.setTotalQuestions(10);
        assertEquals(100.0, attempt.getScorePercentage());
    }

    @Test
    void getScorePercentage_shouldReturn0_whenNoCorrectAnswers() {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setScore(0);
        attempt.setTotalQuestions(10);
        assertEquals(0.0, attempt.getScorePercentage());
    }

    @Test
    void getScorePercentage_shouldReturn50_whenHalfCorrect() {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setScore(5);
        attempt.setTotalQuestions(10);
        assertEquals(50.0, attempt.getScorePercentage());
    }

    @Test
    void getScorePercentage_shouldReturn0_whenTotalQuestionsIsZero() {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setScore(0);
        attempt.setTotalQuestions(0);
        assertEquals(0.0, attempt.getScorePercentage());
    }

    @Test
    void addAttemptAnswer_shouldLinkBidirectionally() {
        QuizAttempt attempt = new QuizAttempt();
        AttemptAnswer answer = new AttemptAnswer();
        attempt.addAttemptAnswer(answer);
        assertEquals(1, attempt.getAttemptAnswers().size());
        assertEquals(attempt, answer.getAttempt());
    }
}
