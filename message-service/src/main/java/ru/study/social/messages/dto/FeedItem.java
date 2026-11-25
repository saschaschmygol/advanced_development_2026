package ru.study.social.messages.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record FeedItem(long id, String text, Author author, @JsonProperty("created_at") LocalDateTime createdAt) {}
