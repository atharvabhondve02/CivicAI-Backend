
package com.civicai.controller;

import com.civicai.service.GeminiAIService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AIAssistantController {

    private final GeminiAIService geminiAIService;

    public AIAssistantController(GeminiAIService geminiAIService) {
        this.geminiAIService = geminiAIService;
    }

    @PostMapping("/ask")
    public ResponseEntity<?> askQuestion(
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Please enter a question."));
        }

        if (question.length() > 2000) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Question is too long."));
        }

        String answer = geminiAIService.askGemini(question);

        Map<String, String> response = new HashMap<>();
        response.put("question", question);
        response.put("answer", answer);

        return ResponseEntity.ok(response);
    }
}
