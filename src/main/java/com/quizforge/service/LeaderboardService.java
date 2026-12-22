package com.quizforge.service;

import com.quizforge.model.QuizAttempt;
import com.quizforge.repository.QuizAttemptRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LeaderboardService {

    private final QuizAttemptRepository attemptRepository;

    public LeaderboardService(QuizAttemptRepository attemptRepository) {
        this.attemptRepository = attemptRepository;
    }

    public List<QuizAttempt> getLeaderboard(Long quizId) {
        return attemptRepository.findByQuizIdOrderByScoreDescTimeSpentSecondsAsc(quizId);
    }

    public List<QuizAttempt> getGlobalLeaderboard() {
        return attemptRepository.findTop20ByOrderByScoreDesc();
    }
}
