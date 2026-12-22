package com.quizforge.dto;

import com.quizforge.model.BloomLevel;
import com.quizforge.model.Difficulty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class GenerateRequest {

    @NotBlank(message = "Le sujet est obligatoire")
    private String subject;

    private String sourceText;

    private Difficulty difficulty = Difficulty.MEDIUM;

    private BloomLevel bloomLevel = BloomLevel.UNDERSTAND;

    @Min(1)
    @Max(30)
    private int numberOfQuestions = 5;

    @Min(2)
    @Max(6)
    private int numberOfAnswers = 4;

    private String language = "fr";

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getSourceText() { return sourceText; }
    public void setSourceText(String sourceText) { this.sourceText = sourceText; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public BloomLevel getBloomLevel() { return bloomLevel; }
    public void setBloomLevel(BloomLevel bloomLevel) { this.bloomLevel = bloomLevel; }

    public int getNumberOfQuestions() { return numberOfQuestions; }
    public void setNumberOfQuestions(int numberOfQuestions) { this.numberOfQuestions = numberOfQuestions; }

    public int getNumberOfAnswers() { return numberOfAnswers; }
    public void setNumberOfAnswers(int numberOfAnswers) { this.numberOfAnswers = numberOfAnswers; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
}
