package com.quizforge.export;

import com.quizforge.model.Answer;
import com.quizforge.model.Question;
import com.quizforge.model.Quiz;
import org.springframework.stereotype.Component;

@Component
public class MoodleExporter {

    public String exportToGift(Quiz quiz) {
        StringBuilder gift = new StringBuilder();
        gift.append("// QCM genere par QuizForge\n");
        gift.append("// Sujet: ").append(quiz.getSubject()).append("\n\n");

        for (Question question : quiz.getQuestions()) {
            gift.append("::").append(question.getText().substring(0, Math.min(50, question.getText().length())))
                    .append("::").append(question.getText()).append(" {\n");

            for (Answer answer : question.getAnswers()) {
                if (answer.isCorrect()) {
                    gift.append("  =").append(answer.getText()).append("\n");
                } else {
                    gift.append("  ~").append(answer.getText()).append("\n");
                }
            }
            gift.append("}\n\n");
        }

        return gift.toString();
    }
}
