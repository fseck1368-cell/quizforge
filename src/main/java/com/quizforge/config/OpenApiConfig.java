package com.quizforge.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "QuizForge API",
                version = "1.0",
                description = "API de QuizForge - Generateur intelligent de QCM par Intelligence Artificielle. "
                        + "Permet la creation, gestion et passation de quiz generes automatiquement via IA, "
                        + "avec support multi-roles (admin, professeur, etudiant), exports multiples et statistiques detaillees.",
                contact = @Contact(name = "QuizForge", url = "https://github.com/quizforge")
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        description = "Authentification JWT Bearer. Obtenez un token via /api/auth/login puis utilisez-le dans le header Authorization.",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}
