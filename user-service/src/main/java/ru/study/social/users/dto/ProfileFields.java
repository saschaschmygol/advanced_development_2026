package ru.study.social.users.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

public record ProfileFields(String firstname, String lastname, String email,
                            @JsonAlias("phone_number") String phone) {}
