package ru.study.social.users.dto;

import java.util.List;

public record ProfileView(long id, String firstname, String lastname, String email, List<String> roles) {}
