package ru.study.social.users.model;

import java.time.Instant;

public record Profile(long id, String firstname, String lastname, String email, String phone,
                      Instant createdAt, Instant updatedAt) {}
