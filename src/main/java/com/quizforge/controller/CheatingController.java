package com.quizforge.controller;

import com.quizforge.model.CheatingEvent;
import com.quizforge.repository.CheatingEventRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cheating")
public class CheatingController {

    private final CheatingEventRepository repository;

    public CheatingController(CheatingEventRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/report")
    public Map<String, String> reportEvent(@RequestBody Map<String, Object> payload) {
        CheatingEvent event = new CheatingEvent();
        event.setQuizId(Long.valueOf(payload.get("quizId").toString()));
        event.setStudentName(payload.get("studentName").toString());
        event.setEventType(payload.get("eventType").toString());
        repository.save(event);
        return Map.of("status", "logged");
    }

    @GetMapping("/quiz/{quizId}")
    public List<CheatingEvent> getEventsForQuiz(@PathVariable Long quizId) {
        return repository.findByQuizIdOrderByDetectedAtDesc(quizId);
    }
}
