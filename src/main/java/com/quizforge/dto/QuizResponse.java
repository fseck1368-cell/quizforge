package com.quizforge.dto;

import com.quizforge.model.BloomLevel;
import com.quizforge.model.Difficulty;

import java.time.LocalDateTime;
import java.util.List;

public class QuizResponse {

    private Long id;
    private String title;
    private String subject;
    private Difficulty difficulty;
    private BloomLevel bloomLevel;
    private LocalDateTime createdAt;
    private List<QuestionDto> questions;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public BloomLevel getBloomLevel() { return bloomLevel; }
    public void setBloomLevel(BloomLevel bloomLevel) { this.bloomLevel = bloomLevel; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<QuestionDto> getQuestions() { return questions; }
    public void setQuestions(List<QuestionDto> questions) { this.questions = questions; }

    public static class QuestionDto {
        private Long id;
        private String text;
        private BloomLevel bloomLevel;
        private List<AnswerDto> answers;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }

        public BloomLevel getBloomLevel() { return bloomLevel; }
        public void setBloomLevel(BloomLevel bloomLevel) { this.bloomLevel = bloomLevel; }

        public List<AnswerDto> getAnswers() { return answers; }
        public void setAnswers(List<AnswerDto> answers) { this.answers = answers; }
    }

    public static class AnswerDto {
        private Long id;
        private String text;
        private boolean correct;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }

        public boolean isCorrect() { return correct; }
        public void setCorrect(boolean correct) { this.correct = correct; }
    }
}
