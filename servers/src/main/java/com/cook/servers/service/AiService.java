package com.cook.servers.service;

import com.cook.servers.common.BizException;
import com.cook.servers.domain.entity.Ingredient;
import com.cook.servers.domain.repository.IngredientRepository;
import com.cook.servers.dto.ai.AiAnalyzeResponse;
import com.cook.servers.dto.ai.RecipeResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiService {

    private static final long MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024;
    private static final Pattern JSON_BLOCK_PATTERN = Pattern.compile("\\{[\\s\\S]*\\}");
    private static final String CHINESE_OUTPUT_CONSTRAINT = """
            Hard constraints:
            1) Return valid JSON only, no markdown, no code fences, no extra commentary.
            2) Keep JSON field names exactly as requested.
            3) All natural-language text values MUST be Simplified Chinese.
            4) Do not output English sentences in text values.
            """;

    private final ChatModel chatModel;
    private final IngredientRepository ingredientRepository;
    private final ObjectMapper objectMapper;

    public AiAnalyzeResponse analyzeImage(Long userId, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new BizException("please upload an image");
        }
        if (image.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new BizException("image size must be <= 5MB");
        }

        try {
            String inventoryContext = buildIngredientContext(userId);
            String contentType = normalizeImageContentType(image.getContentType());
            byte[] imageBytes = image.getBytes();
            String imageSha256 = sha256Hex(imageBytes);

            log.info(
                    "ai analyze upload received userId={}, fileName={}, contentType={}, sizeBytes={}, sha256={}",
                    userId,
                    image.getOriginalFilename(),
                    contentType,
                    imageBytes.length,
                    imageSha256
            );

            String instruction = """
                    You are a kitchen inventory assistant.
                    Task: identify the most likely ingredient in the image and estimate an expiry date.
                    Existing fridge context: %s

                    You will receive exactly one attached image in this message.
                    Focus only on this attached image content for recognition.

                    %s

                    Return JSON only:
                    {
                      "name": "ingredient name",
                      "estimatedExpireDate": "YYYY-MM-DD",
                      "confidence": 0.0,
                      "comment": "short explanation"
                    }
                    """.formatted(inventoryContext, CHINESE_OUTPUT_CONSTRAINT);

            String raw = callChatWithImage(instruction, image.getOriginalFilename(), contentType, imageBytes);
            return parseAnalyzeResponse(raw);
        } catch (IOException exception) {
            throw new BizException("failed to read image");
        }
    }

    public RecipeResponse suggestRecipes(Long userId, String style) {
        List<Ingredient> ingredients = ingredientRepository.findTop50ByUserIdOrderByExpireDateAsc(userId);
        if (ingredients.isEmpty()) {
            return new RecipeResponse(List.of());
        }

        String inventoryContext = ingredients.stream()
                .map(item -> item.getName() + "(qty:" + item.getQuantity().stripTrailingZeros().toPlainString()
                        + item.getUnit() + ",expire:" + item.getExpireDate() + ")")
                .toList()
                .toString();
        String styleText = style == null || style.isBlank() ? "no special preference" : style.trim();
        String prompt = """
                You are a home cooking assistant.
                Generate 3 practical recipes based on available ingredients.
                Available ingredients: %s
                Taste/preferences: %s

                %s

                Return JSON only:
                {
                  "items": [
                    {
                      "title": "recipe title",
                      "description": "one-line description",
                      "ingredients": ["item1", "item2"],
                      "steps": ["step1", "step2", "step3"]
                    }
                  ]
                }
                """.formatted(inventoryContext, styleText, CHINESE_OUTPUT_CONSTRAINT);

        String raw = chatModel.call(prompt);
        return parseRecipeResponse(raw);
    }

    private String buildIngredientContext(Long userId) {
        List<Ingredient> ingredients = ingredientRepository.findTop50ByUserIdOrderByExpireDateAsc(userId);
        if (ingredients.isEmpty()) {
            return "inventory is empty";
        }
        return ingredients.stream()
                .map(item -> item.getName() + "(expire:" + item.getExpireDate() + ")")
                .toList()
                .toString();
    }

    private String callChatWithImage(String instruction, String fileName, String contentType, byte[] imageBytes) {
        MimeType mimeType = parseMimeType(contentType);
        ByteArrayResource imageResource = new ByteArrayResource(imageBytes);
        Media media = Media.builder()
                .name(fileName == null || fileName.isBlank() ? "upload-image" : fileName)
                .mimeType(mimeType)
                .data(imageResource)
                .build();
        UserMessage userMessage = UserMessage.builder()
                .text(instruction)
                .media(media)
                .build();
        Prompt prompt = new Prompt(userMessage);
        ChatResponse chatResponse = chatModel.call(prompt);
        if (chatResponse == null || chatResponse.getResult() == null || chatResponse.getResult().getOutput() == null) {
            return "";
        }
        return chatResponse.getResult().getOutput().getText();
    }

    private String normalizeImageContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return "image/jpeg";
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        if (!normalized.startsWith("image/")) {
            return "image/jpeg";
        }
        return normalized;
    }

    private MimeType parseMimeType(String contentType) {
        try {
            return MimeTypeUtils.parseMimeType(contentType);
        } catch (Exception exception) {
            return MimeTypeUtils.IMAGE_JPEG;
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            return HexFormat.of().formatHex(hash);
        } catch (Exception exception) {
            return "sha256-unavailable";
        }
    }

    private AiAnalyzeResponse parseAnalyzeResponse(String raw) {
        try {
            JsonNode root = objectMapper.readTree(extractJsonBlock(raw));
            String name = readText(root, "name", "unknown ingredient");
            String expireDate = readText(root, "estimatedExpireDate", "");
            double confidence = root.path("confidence").asDouble(0.2);
            String comment = readText(root, "comment", "incomplete model response");
            return new AiAnalyzeResponse(name, expireDate, confidence, comment);
        } catch (Exception exception) {
            return new AiAnalyzeResponse("unknown ingredient", "", 0.1, summarize(raw));
        }
    }

    private RecipeResponse parseRecipeResponse(String raw) {
        try {
            JsonNode root = objectMapper.readTree(extractJsonBlock(raw));
            JsonNode itemsNode = root.path("items");
            if (!itemsNode.isArray()) {
                return fallbackRecipeResponse(raw);
            }

            List<RecipeResponse.RecipeItem> items = new ArrayList<>();
            for (JsonNode itemNode : itemsNode) {
                items.add(new RecipeResponse.RecipeItem(
                        readText(itemNode, "title", "untitled recipe"),
                        readText(itemNode, "description", ""),
                        readTextList(itemNode.path("ingredients")),
                        readTextList(itemNode.path("steps"))
                ));
            }
            return new RecipeResponse(items);
        } catch (Exception exception) {
            return fallbackRecipeResponse(raw);
        }
    }

    private RecipeResponse fallbackRecipeResponse(String raw) {
        return new RecipeResponse(List.of(new RecipeResponse.RecipeItem(
                "AI response parse failed",
                "Please verify model output format or switch model",
                List.of("check server logs"),
                List.of(summarize(raw))
        )));
    }

    private String extractJsonBlock(String raw) {
        if (raw == null) {
            return "{}";
        }
        Matcher matcher = JSON_BLOCK_PATTERN.matcher(raw);
        if (matcher.find()) {
            return matcher.group();
        }
        return raw;
    }

    private String readText(JsonNode node, String field, String fallback) {
        String value = node.path(field).asText("");
        return value == null || value.isBlank() ? fallback : value;
    }

    private List<String> readTextList(JsonNode node) {
        if (!node.isArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonNode item : node) {
            String value = item.asText("");
            if (!value.isBlank()) {
                values.add(value);
            }
        }
        return values;
    }

    private String summarize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "model returned no content";
        }
        String trimmed = raw.trim();
        return trimmed.length() > 220 ? trimmed.substring(0, 220) : trimmed;
    }
}
