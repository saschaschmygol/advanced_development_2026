package ru.study.social.messages.dto;

import java.util.List;

public record CursorPage(List<PostView> items, Long next, int limit) {}
