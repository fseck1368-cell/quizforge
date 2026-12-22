package com.quizforge.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.quizforge.model.Answer;
import com.quizforge.model.Question;
import com.quizforge.model.Quiz;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;

@Component
public class PdfExporter {

    public byte[] export(Quiz quiz) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        Document document = new Document();
        PdfWriter.getInstance(document, out);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font questionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font answerFont = FontFactory.getFont(FontFactory.HELVETICA, 11);

        document.add(new Paragraph(quiz.getTitle(), titleFont));
        document.add(new Paragraph("Sujet: " + quiz.getSubject()));
        document.add(new Paragraph("Difficulte: " + quiz.getDifficulty()));
        document.add(new Paragraph(" "));

        int qNum = 1;
        for (Question question : quiz.getQuestions()) {
            document.add(new Paragraph(qNum + ". " + question.getText(), questionFont));

            char letter = 'A';
            for (Answer answer : question.getAnswers()) {
                String prefix = "   " + letter + ") ";
                document.add(new Paragraph(prefix + answer.getText(), answerFont));
                letter++;
            }
            document.add(new Paragraph(" "));
            qNum++;
        }

        document.add(new Paragraph(" "));
        document.add(new Paragraph("--- CORRIGE ---", titleFont));
        document.add(new Paragraph(" "));

        qNum = 1;
        for (Question question : quiz.getQuestions()) {
            for (Answer answer : question.getAnswers()) {
                if (answer.isCorrect()) {
                    document.add(new Paragraph(qNum + ". " + answer.getText(), answerFont));
                    break;
                }
            }
            qNum++;
        }

        document.close();
        return out.toByteArray();
    }
}
