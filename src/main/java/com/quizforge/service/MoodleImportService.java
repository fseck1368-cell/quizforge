package com.quizforge.service;

import com.quizforge.model.*;
import com.quizforge.repository.QuizRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MoodleImportService {

    private final QuizRepository quizRepository;

    public MoodleImportService(QuizRepository quizRepository) {
        this.quizRepository = quizRepository;
    }

    @Transactional
    public Quiz importGift(String giftContent, String subject) {
        Quiz quiz = new Quiz();
        quiz.setTitle("Import Moodle - " + subject);
        quiz.setSubject(subject);
        quiz.setDifficulty(Difficulty.MEDIUM);
        quiz.setBloomLevel(BloomLevel.UNDERSTAND);

        String[] blocks = giftContent.split("\\n\\n+");
        for (String block : blocks) {
            block = block.trim();
            if (block.isEmpty() || block.startsWith("//")) continue;

            Question question = parseGiftQuestion(block);
            if (question != null) {
                quiz.addQuestion(question);
            }
        }

        if (quiz.getQuestions().isEmpty()) {
            throw new RuntimeException("Aucune question valide trouvee dans le fichier GIFT");
        }

        return quizRepository.save(quiz);
    }

    private Question parseGiftQuestion(String block) {
        Pattern pattern = Pattern.compile("^(.+?)\\{(.+?)\\}$", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(block);
        if (!matcher.find()) return null;

        String questionText = matcher.group(1).trim();
        if (questionText.startsWith("::")) {
            int end = questionText.indexOf("::", 2);
            if (end > 0) questionText = questionText.substring(end + 2).trim();
        }

        String answersBlock = matcher.group(2).trim();
        Question question = new Question();
        question.setText(questionText);
        question.setBloomLevel(BloomLevel.UNDERSTAND);

        String[] lines = answersBlock.split("\\n");
        for (String line : lines) {
            line = line.trim();
            if (line.startsWith("=")) {
                Answer a = new Answer();
                a.setText(line.substring(1).trim());
                a.setCorrect(true);
                question.addAnswer(a);
            } else if (line.startsWith("~")) {
                Answer a = new Answer();
                a.setText(line.substring(1).trim());
                a.setCorrect(false);
                question.addAnswer(a);
            }
        }

        return question.getAnswers().isEmpty() ? null : question;
    }
}
