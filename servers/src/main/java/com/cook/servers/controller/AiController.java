package com.cook.servers.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.cook.servers.dto.ai.AiAnalyzeResponse;
import com.cook.servers.dto.ai.RecipeRequest;
import com.cook.servers.dto.ai.RecipeResponse;
import com.cook.servers.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping(value = "/analyze-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AiAnalyzeResponse analyzeImage(@RequestPart("image") MultipartFile image) {
        return aiService.analyzeImage(currentUserId(), image);
    }

    @PostMapping("/recipes")
    public RecipeResponse suggestRecipes(@Valid @RequestBody RecipeRequest request) {
        return aiService.suggestRecipes(currentUserId(), request.style());
    }

    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }
}
