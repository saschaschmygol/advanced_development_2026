package ru.study.social.messages.model;

public record PostQuery(Long authorId, Long subscriberId, Long beforeId, int limit, int offset) {}
