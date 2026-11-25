package ru.study.social.users.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.study.social.users.util.Api;
import ru.study.social.users.dto.UserSummary;
import ru.study.social.users.model.Profile;
import ru.study.social.users.model.ProfileDetails;
import ru.study.social.users.model.Role;
import ru.study.social.users.util.ProfileValidation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class ProfileService {
    private static final RowMapper<Profile> PROFILE = (row, index) -> new Profile(
            row.getLong("id"), row.getString("firstname"), row.getString("lastname"),
            row.getString("email"), row.getString("phone"),
            row.getObject("created_at", OffsetDateTime.class).toInstant(),
            row.getObject("updated_at", OffsetDateTime.class).toInstant());
    private static final RowMapper<UserSummary> SUMMARY = (row, index) -> new UserSummary(
            row.getLong("id"), row.getString("firstname"), row.getString("lastname"));
    private static final RowMapper<Role> ROLE = (row, index) -> new Role(row.getLong("id"), row.getString("name"));

    private final JdbcTemplate db;

    public ProfileService(JdbcTemplate db) {
        this.db = db;
    }

    @Transactional
    public ProfileDetails create(String firstname, String lastname, String email, String phone, String defaultRole) {
        try {
            long id = db.queryForObject("""
                    INSERT INTO profiles (firstname, lastname, email, phone) VALUES (?, ?, ?, ?)
                    RETURNING id
                    """, Long.class, Api.required(firstname, "firstname", 100),
                    Api.required(lastname, "lastname", 100), ProfileValidation.email(email), ProfileValidation.phone(phone));
            setRole(id, defaultRole, true);
            return details(id);
        } catch (DuplicateKeyException duplicate) {
            throw Api.failure(HttpStatus.CONFLICT, "email_taken", "Этот email уже зарегистрирован");
        }
    }

    public ProfileDetails details(long id) {
        Profile profile = find(id);
        return new ProfileDetails(id, profile.firstname(), profile.lastname(), profile.email(), profile.phone(),
                assignedRoles(id).stream().map(Role::name).toList(), profile.createdAt(), profile.updatedAt());
    }

    public UserSummary publicProfile(long id) {
        Profile profile = find(id);
        return new UserSummary(id, profile.firstname(), profile.lastname());
    }

    @Transactional
    public ProfileDetails update(long id, String firstname, String lastname, String email, String phone) {
        Api.positive(id);
        if (firstname == null && lastname == null && email == null && phone == null) {
            return details(id);
        }
        try {
            int changed = db.update("""
                    UPDATE profiles SET firstname = COALESCE(?, firstname), lastname = COALESCE(?, lastname),
                        email = COALESCE(?, email), phone = CASE WHEN ? THEN ? ELSE phone END,
                        updated_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                    """, firstname == null ? null : Api.required(firstname, "firstname", 100),
                    lastname == null ? null : Api.required(lastname, "lastname", 100),
                    email == null ? null : ProfileValidation.email(email), phone != null, ProfileValidation.phone(phone), id);
            requireChanged(changed);
            return details(id);
        } catch (DuplicateKeyException duplicate) {
            throw Api.failure(HttpStatus.CONFLICT, "email_taken", "Этот email уже зарегистрирован");
        }
    }

    public List<UserSummary> byRole(String role, int page, int limit) {
        if (page < 1) {
            throw Api.failure(HttpStatus.BAD_REQUEST, "invalid_page", "page должен быть больше нуля");
        }
        long roleId = role(role).id();
        return db.query("""
                SELECT p.id, p.firstname, p.lastname
                FROM profile_roles pr JOIN profiles p ON p.id = pr.profile_id
                WHERE pr.role_id = ? ORDER BY p.id LIMIT ? OFFSET ?
                """, SUMMARY, roleId, Api.limit(limit), (page - 1L) * limit);
    }

    public void delete(long id) {
        requireChanged(db.update("DELETE FROM profiles WHERE id = ?", Api.positive(id)));
    }

    public List<Role> roles() {
        return db.query("SELECT id, name FROM roles ORDER BY id", ROLE);
    }

    public List<Role> userRoles(long id) {
        find(id);
        return assignedRoles(id);
    }

    @Transactional
    public List<Role> setRole(long id, String name, boolean grant) {
        // Serialize role changes with profile deletion.
        var locked = db.query("SELECT id FROM profiles WHERE id = ? FOR UPDATE",
                (row, index) -> row.getLong("id"), Api.positive(id));
        if (locked.isEmpty()) {
            throw missing();
        }
        long roleId = role(name).id();
        if (grant) {
            db.update("""
                    INSERT INTO profile_roles (profile_id, role_id) VALUES (?, ?)
                    ON CONFLICT (profile_id, role_id) DO NOTHING
                    """, id, roleId);
        } else {
            db.update("DELETE FROM profile_roles WHERE profile_id = ? AND role_id = ?", id, roleId);
        }
        return assignedRoles(id);
    }

    private List<Role> assignedRoles(long id) {
        return db.query("""
                SELECT r.id, r.name FROM profile_roles pr JOIN roles r ON r.id = pr.role_id
                WHERE pr.profile_id = ? ORDER BY r.id
                """, ROLE, id);
    }

    private Role role(String name) {
        String normalized = Api.required(name, "role", 30).toLowerCase(Locale.ROOT);
        return db.query("SELECT id, name FROM roles WHERE name = ?", ROLE, normalized)
                .stream().findFirst().orElseThrow(() ->
                        Api.failure(HttpStatus.NOT_FOUND, "role_not_found", "Роль не найдена"));
    }

    private Profile find(long id) {
        return db.query("SELECT * FROM profiles WHERE id = ?", PROFILE, Api.positive(id))
                .stream().findFirst().orElseThrow(ProfileService::missing);
    }

    private static void requireChanged(int count) {
        if (count == 0) {
            throw missing();
        }
    }

    private static RuntimeException missing() {
        return Api.failure(HttpStatus.NOT_FOUND, "user_not_found", "Пользователь не найден");
    }
}
