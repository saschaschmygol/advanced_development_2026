package ru.study.social.messages.model;

import java.time.Instant;

public record Post(long id, long authorId, String text, Instant createdAt, Instant updatedAt) {}
