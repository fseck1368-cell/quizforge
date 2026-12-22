package com.quizforge.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class ExamMonitorController {

    private final SimpMessagingTemplate messagingTemplate;
    private static final Map<String, Map<String, Object>> activeStudents = new ConcurrentHashMap<>();

    public ExamMonitorController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/exam.join")
    public void studentJoined(Map<String, Object> payload) {
        String quizId = payload.get("quizId").toString();
        String studentName = payload.get("studentName").toString();
        activeStudents.put(studentName + "_" + quizId, Map.of(
                "studentName", studentName,
                "quizId", quizId,
                "currentQuestion", 1,
                "joinedAt", LocalDateTime.now().toString(),
                "status", "EN_COURS"
        ));
        messagingTemplate.convertAndSend("/topic/monitor/" + quizId, Map.of(
                "type", "JOIN",
                "studentName", studentName,
                "students", getStudentsForQuiz(quizId)
        ));
    }

    @MessageMapping("/exam.progress")
    public void studentProgress(Map<String, Object> payload) {
        String quizId = payload.get("quizId").toString();
        String studentName = payload.get("studentName").toString();
        int currentQuestion = ((Number) payload.get("currentQuestion")).intValue();
        int totalQuestions = ((Number) payload.get("totalQuestions")).intValue();
        String key = studentName + "_" + quizId;
        activeStudents.put(key, Map.of(
                "studentName", studentName,
                "quizId", quizId,
                "currentQuestion", currentQuestion,
                "totalQuestions", totalQuestions,
                "status", "EN_COURS"
        ));
        messagingTemplate.convertAndSend("/topic/monitor/" + quizId, Map.of(
                "type", "PROGRESS",
                "studentName", studentName,
                "currentQuestion", currentQuestion,
                "totalQuestions", totalQuestions,
                "students", getStudentsForQuiz(quizId)
        ));
    }

    @MessageMapping("/exam.finish")
    public void studentFinished(Map<String, Object> payload) {
        String quizId = payload.get("quizId").toString();
        String studentName = payload.get("studentName").toString();
        String key = studentName + "_" + quizId;
        activeStudents.remove(key);
        messagingTemplate.convertAndSend("/topic/monitor/" + quizId, Map.of(
                "type", "FINISH",
                "studentName", studentName,
                "students", getStudentsForQuiz(quizId)
        ));
    }

    @MessageMapping("/exam.cheating")
    public void cheatingDetected(Map<String, Object> payload) {
        String quizId = payload.get("quizId").toString();
        String studentName = payload.get("studentName").toString();
        String eventType = payload.get("eventType").toString();
        messagingTemplate.convertAndSend("/topic/monitor/" + quizId, Map.of(
                "type", "CHEATING_ALERT",
                "studentName", studentName,
                "eventType", eventType,
                "timestamp", LocalDateTime.now().toString()
        ));
    }

    @GetMapping("/monitor/{quizId}")
    public String monitorPage(@PathVariable String quizId, org.springframework.ui.Model model) {
        model.addAttribute("quizId", quizId);
        return "monitor";
    }

    private List<Map<String, Object>> getStudentsForQuiz(String quizId) {
        return activeStudents.values().stream()
                .filter(s -> quizId.equals(s.get("quizId").toString()))
                .collect(Collectors.toList());
    }
}
