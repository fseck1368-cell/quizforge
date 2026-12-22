package com.quizforge.service;

import com.quizforge.dto.GenerateRequest;
import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

    public String buildQcmPrompt(GenerateRequest request) {
        return """
                Tu es un expert en pedagogie et en creation d'examens.
                Genere un QCM (Questionnaire a Choix Multiples) avec les parametres suivants:

                - Sujet: %s
                - Nombre de questions: %d
                - Nombre de reponses par question: %d
                - Difficulte: %s
                - Niveau taxonomie de Bloom: %s
                - Langue: %s

                %s

                REGLES IMPORTANTES:
                1. Chaque question doit avoir exactement UNE seule bonne reponse
                2. Les distracteurs (mauvaises reponses) doivent etre plausibles
                3. Evite les formulations negatives ("lequel n'est PAS...")
                4. Les questions doivent couvrir differents aspects du sujet
                5. Adapte le vocabulaire au niveau de difficulte

                FORMAT DE REPONSE (JSON strict):
                {
                  "title": "Titre du QCM",
                  "questions": [
                    {
                      "text": "Texte de la question",
                      "bloomLevel": "REMEMBER|UNDERSTAND|APPLY|ANALYZE|EVALUATE|CREATE",
                      "answers": [
                        {"text": "Reponse A", "correct": true},
                        {"text": "Reponse B", "correct": false},
                        {"text": "Reponse C", "correct": false},
                        {"text": "Reponse D", "correct": false}
                      ]
                    }
                  ]
                }

                Reponds UNIQUEMENT avec le JSON, sans texte avant ou apres.
                """.formatted(
                request.getSubject(),
                request.getNumberOfQuestions(),
                request.getNumberOfAnswers(),
                request.getDifficulty().name(),
                request.getBloomLevel().name(),
                request.getLanguage(),
                request.getSourceText() != null
                        ? "Contenu source a utiliser:\n" + request.getSourceText()
                        : ""
        );
    }
}
