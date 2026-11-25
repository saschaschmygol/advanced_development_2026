package ru.study.social.users.model;

import java.time.Instant;
import java.util.List;

public record ProfileDetails(long id, String firstname, String lastname, String email, String phone,
                             List<String> roles, Instant createdAt, Instant updatedAt) {}
