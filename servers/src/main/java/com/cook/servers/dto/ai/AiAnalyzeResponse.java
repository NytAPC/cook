package com.cook.servers.dto.ai;

public record AiAnalyzeResponse(
        String name,
        String estimatedExpireDate,
        double confidence,
        String comment
) {}
