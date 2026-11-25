package ru.study.social.messages.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record MessageView(long id, String text, @JsonProperty("author_id") long authorId,
                          @JsonProperty("created_at") LocalDateTime createdAt) {}
