package com.justiceassist.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AIService {

    private static final Logger logger = LoggerFactory.getLogger(AIService.class);
    private static final int MAX_AGENT_ITERATIONS = 5;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ForensicService forensicService;

    public AIService(ForensicService forensicService) {
        this.restClient = RestClient.create();
        this.objectMapper = new ObjectMapper();
        this.forensicService = forensicService;
    }

    public Map<String, String> analyzeReport(String extractedText, String metadata, Map<String, Object> forensicAnalysis) {
        Map<String, String> result = new HashMap<>();

        try {
            String prompt = buildAnalysisPrompt(extractedText, metadata, forensicAnalysis);
            String response = runAgentLoop(prompt, forensicAnalysis);

            // Parse the response for summary and details
            result.put("summary", extractSummary(response));
            result.put("details", response);

        } catch (Exception e) {
            logger.error("AI analysis failed: {}", e.getMessage());
            result.put("summary", "Analysis failed: " + e.getMessage());
            result.put("details", "Error during AI analysis");
        }

        return result;
    }

    private String buildAnalysisPrompt(String extractedText, String metadata, Map<String, Object> forensicAnalysis) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a forensic analyst AI assistant. Analyze the following document content for potential security threats, fraud indicators, or suspicious patterns.\n\n");
        
        prompt.append("## Document Content:\n");
        prompt.append(truncateText(extractedText, 8000));
        prompt.append("\n\n");

        if (metadata != null && !metadata.equals("{}")) {
            prompt.append("## File Metadata:\n");
            prompt.append(metadata);
            prompt.append("\n\n");
        }

        if (forensicAnalysis != null && !forensicAnalysis.isEmpty()) {
            prompt.append("## Preliminary Forensic Analysis:\n");
            try {
                prompt.append(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(forensicAnalysis));
            } catch (Exception e) {
                prompt.append("Error serializing forensic analysis");
            }
            prompt.append("\n\n");
        }

        prompt.append("## Instructions:\n");
        prompt.append("1. Identify any suspicious IP addresses, URLs, email addresses, phone numbers, or other indicators of compromise.\n");
        prompt.append("2. Flag any potential fraud patterns, phishing attempts, or social engineering tactics.\n");
        prompt.append("3. Analyze metadata for inconsistencies or signs of document manipulation.\n");
        prompt.append("4. If you need more information about specific IPs or URLs, you can request tool calls.\n");
        prompt.append("5. Provide a comprehensive forensic summary with risk assessment.\n\n");

        prompt.append("Available Tools:\n");
        prompt.append("- inspect_ips: Looks up IP addresses for geolocation and ISP information\n");
        prompt.append("- inspect_urls: Checks URLs for redirects, security headers, and potential threats\n\n");

        prompt.append("Respond with your analysis. If you need to use tools, respond with a JSON object containing 'tool_calls' array.\n");

        return prompt.toString();
    }

    private String runAgentLoop(String initialPrompt, Map<String, Object> forensicAnalysis) {
        String currentPrompt = initialPrompt;
        StringBuilder conversationHistory = new StringBuilder();
        
        for (int iteration = 0; iteration < MAX_AGENT_ITERATIONS; iteration++) {
            logger.info("Agent iteration {}", iteration + 1);

            String response = callGeminiAPI(currentPrompt);
            if (response == null || response.isEmpty()) {
                return conversationHistory.toString() + "\nAPI call failed.";
            }

            // Check if response contains tool calls
            if (containsToolCalls(response)) {
                try {
                    JsonNode toolCalls = parseToolCalls(response);
                    if (toolCalls != null && toolCalls.isArray()) {
                        StringBuilder toolResults = new StringBuilder();
                        toolResults.append("Tool Results:\n");

                        for (JsonNode toolCall : toolCalls) {
                            String toolName = toolCall.get("name").asText();
                            JsonNode args = toolCall.get("arguments");
                            
                            String toolResult = executeToolCall(toolName, args);
                            toolResults.append("- ").append(toolName).append(": ").append(toolResult).append("\n");
                        }

                        conversationHistory.append("Assistant requested tools.\n");
                        conversationHistory.append(toolResults);
                        
                        // Continue the conversation with tool results
                        currentPrompt = toolResults + "\n\nContinue your analysis based on these results.";
                    }
                } catch (Exception e) {
                    logger.error("Error processing tool calls: {}", e.getMessage());
                    conversationHistory.append(response);
                    break;
                }
            } else {
                // No tool calls, this is the final response
                conversationHistory.append(response);
                break;
            }
        }

        return conversationHistory.toString();
    }

    private String callGeminiAPI(String prompt) {
        try {
            String url = geminiApiUrl + "?key=" + geminiApiKey;

            ObjectNode requestBody = objectMapper.createObjectNode();
            ArrayNode contents = requestBody.putArray("contents");
            ObjectNode content = contents.addObject();
            ArrayNode parts = content.putArray("parts");
            ObjectNode part = parts.addObject();
            part.put("text", prompt);

            // Add generation config for tool use
            ObjectNode generationConfig = requestBody.putObject("generationConfig");
            generationConfig.put("temperature", 0.7);
            generationConfig.put("maxOutputTokens", 4096);

            String requestJson = objectMapper.writeValueAsString(requestBody);
            logger.debug("Calling Gemini API with prompt length: {}", prompt.length());

            String response = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestJson)
                .retrieve()
                .body(String.class);

            if (response != null) {
                JsonNode responseJson = objectMapper.readTree(response);
                JsonNode candidates = responseJson.get("candidates");
                if (candidates != null && candidates.isArray() && candidates.size() > 0) {
                    JsonNode firstCandidate = candidates.get(0);
                    JsonNode contentNode = firstCandidate.get("content");
                    if (contentNode != null) {
                        JsonNode partsNode = contentNode.get("parts");
                        if (partsNode != null && partsNode.isArray() && partsNode.size() > 0) {
                            return partsNode.get(0).get("text").asText();
                        }
                    }
                }
            }

            logger.warn("Unexpected Gemini API response format");
            return "";
        } catch (Exception e) {
            logger.error("Gemini API call failed: {}", e.getMessage());
            return "";
        }
    }

    private boolean containsToolCalls(String response) {
        return response.contains("\"tool_calls\"") || response.contains("\"function_call\"");
    }

    private JsonNode parseToolCalls(String response) {
        try {
            // Try to find and parse JSON object with tool_calls
            int startIdx = response.indexOf("{");
            int endIdx = response.lastIndexOf("}");
            if (startIdx >= 0 && endIdx > startIdx) {
                String jsonStr = response.substring(startIdx, endIdx + 1);
                JsonNode json = objectMapper.readTree(jsonStr);
                if (json.has("tool_calls")) {
                    return json.get("tool_calls");
                }
            }
        } catch (Exception e) {
            logger.warn("Could not parse tool calls from response: {}", e.getMessage());
        }
        return null;
    }

    private String executeToolCall(String toolName, JsonNode args) {
        logger.info("Executing tool: {} with args: {}", toolName, args);

        try {
            switch (toolName) {
                case "inspect_ips":
                    List<String> ips = new ArrayList<>();
                    if (args.has("ips") && args.get("ips").isArray()) {
                        for (JsonNode ip : args.get("ips")) {
                            ips.add(ip.asText());
                        }
                    }
                    return forensicService.inspectIPs(ips);

                case "inspect_urls":
                    List<String> urls = new ArrayList<>();
                    if (args.has("urls") && args.get("urls").isArray()) {
                        for (JsonNode url : args.get("urls")) {
                            urls.add(url.asText());
                        }
                    }
                    return forensicService.inspectURLs(urls);

                default:
                    return "Unknown tool: " + toolName;
            }
        } catch (Exception e) {
            return "Tool execution error: " + e.getMessage();
        }
    }

    private String extractSummary(String fullResponse) {
        // Try to extract a summary section if present
        String[] lines = fullResponse.split("\n");
        StringBuilder summary = new StringBuilder();
        boolean inSummary = false;

        for (String line : lines) {
            if (line.toLowerCase().contains("summary") || line.toLowerCase().contains("conclusion")) {
                inSummary = true;
            }
            if (inSummary) {
                summary.append(line).append("\n");
                if (summary.length() > 500) break;
            }
        }

        if (summary.length() > 0) {
            return summary.toString().trim();
        }

        // Return first 500 chars as summary if no explicit summary found
        return truncateText(fullResponse, 500);
    }

    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }

    // Direct analysis endpoint without file upload
    public String analyzeText(String text) {
        String prompt = "Analyze the following text for potential security concerns, fraud indicators, or suspicious content:\n\n" + text;
        return callGeminiAPI(prompt);
    }
}
