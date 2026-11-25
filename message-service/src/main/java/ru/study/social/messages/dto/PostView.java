package ru.study.social.messages.dto;

import java.time.Instant;

public record PostView(long id, long authorId, String text, Author author, Instant createdAt, Instant updatedAt) {}
