package com.justiceassist.controller;

import com.justiceassist.service.AIService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AIController {

    private final AIService aiService;

    public AIController(AIService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyzeText(@RequestBody Map<String, String> request) {
        String text = request.get("text");
        if (text == null || text.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Text is required for analysis");
            return ResponseEntity.badRequest().body(error);
        }

        String result = aiService.analyzeText(text);

        Map<String, Object> response = new HashMap<>();
        response.put("analysis", result);
        return ResponseEntity.ok(response);
    }
}
