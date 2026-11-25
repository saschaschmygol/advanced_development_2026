package ru.study.social.users.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.study.social.users.util.Api;
import ru.study.social.users.dto.ProfileFields;
import ru.study.social.users.dto.ProfileView;
import ru.study.social.users.dto.UserSummary;
import ru.study.social.users.model.ProfileDetails;
import ru.study.social.users.model.Role;
import ru.study.social.users.service.ProfileService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
class UserController {
    private final ProfileService profiles;

    UserController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @PostMapping("/auth/register")
    ResponseEntity<ProfileView> register(@RequestBody ProfileFields fields) {
        var profile = profiles.create(fields.firstname(), fields.lastname(), fields.email(), fields.phone(),
                "subscriber");
        return ResponseEntity.status(HttpStatus.CREATED).body(view(profile));
    }

    @PostMapping("/auth/login")
    void login() {
        throw Api.failure(HttpStatus.NOT_IMPLEMENTED, "login_disabled", "Вход в этой версии отключён");
    }

    @GetMapping("/users/me")
    ProfileView me(@RequestHeader("X-User-Id") long id) {
        return view(profiles.details(id));
    }

    @PatchMapping("/users/me")
    ProfileView update(@RequestHeader("X-User-Id") long id, @RequestBody ProfileFields fields) {
        var profile = profiles.update(id, fields.firstname(), fields.lastname(), fields.email(), fields.phone());
        return view(profile);
    }

    @GetMapping("/users/{id}")
    UserSummary user(@PathVariable long id) {
        return profiles.publicProfile(id);
    }

    @GetMapping(value = "/users", params = "role")
    Map<String, Object> byRole(@RequestParam String role, @RequestParam(defaultValue = "1") int page,
                               @RequestParam(defaultValue = "20") int limit) {
        return Map.of("items", profiles.byRole(role, page, limit), "page", page, "limit", limit);
    }

    @DeleteMapping("/users/{id}")
    ResponseEntity<Void> delete(@PathVariable long id) {
        profiles.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/roles")
    Map<String, List<Role>> roles() {
        return Map.of("items", profiles.roles());
    }

    @GetMapping("/users/{id}/roles")
    Map<String, List<Role>> userRoles(@PathVariable long id) {
        return Map.of("items", profiles.userRoles(id));
    }

    @PutMapping("/users/{id}/roles/{role}")
    ResponseEntity<Void> grant(@PathVariable long id, @PathVariable String role) {
        profiles.setRole(id, role, true);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{id}/roles/{role}")
    ResponseEntity<Void> revoke(@PathVariable long id, @PathVariable String role) {
        profiles.setRole(id, role, false);
        return ResponseEntity.noContent().build();
    }

    private ProfileView view(ProfileDetails profile) {
        return new ProfileView(profile.id(), profile.firstname(), profile.lastname(), profile.email(), profile.roles());
    }
}
