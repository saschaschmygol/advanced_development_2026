package ru.study.social.messages.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.study.social.messages.util.Api;
import ru.study.social.messages.model.Post;
import ru.study.social.messages.model.PostQuery;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class TimelineService {
    private static final RowMapper<Post> POST = (row, index) -> {
        var updated = row.getObject("updated_at", OffsetDateTime.class);
        return new Post(row.getLong("id"), row.getLong("author_id"), row.getString("text"),
                row.getObject("created_at", OffsetDateTime.class).toInstant(),
                updated == null ? null : updated.toInstant());
    };

    private final JdbcTemplate db;
    private final NamedParameterJdbcTemplate namedDb;

    public TimelineService(JdbcTemplate db) {
        this.db = db;
        this.namedDb = new NamedParameterJdbcTemplate(db);
    }

    public Post publish(long authorId, String text) {
        return db.queryForObject("""
                INSERT INTO posts (author_id, text) VALUES (?, ?)
                RETURNING id, author_id, text, created_at, updated_at
                """, POST, authorId, text);
    }

    public Post get(long id) {
        return db.query("SELECT * FROM posts WHERE id = ? AND deleted_at IS NULL", POST, Api.positive(id))
                .stream().findFirst().orElseThrow(TimelineService::missing);
    }

    @Transactional
    public Post edit(long id, String text) {
        int changed = db.update("""
                UPDATE posts SET text = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND deleted_at IS NULL
                """, Api.required(text, "text", 5000), Api.positive(id));
        if (changed == 0) {
            throw missing();
        }
        return get(id);
    }

    public void delete(long id) {
        int changed = db.update("""
                UPDATE posts SET deleted_at = CURRENT_TIMESTAMP WHERE id = ? AND deleted_at IS NULL
                """, Api.positive(id));
        if (changed == 0) {
            throw missing();
        }
    }

    public List<Post> list(PostQuery query) {
        var sql = new StringBuilder("SELECT p.* FROM posts p WHERE p.deleted_at IS NULL");
        var params = new MapSqlParameterSource("limit", query.limit()).addValue("offset", query.offset());
        if (query.authorId() != null) {
            sql.append(" AND p.author_id = :author");
            params.addValue("author", Api.positive(query.authorId()));
        }
        if (query.subscriberId() != null) {
            sql.append("""
                     AND EXISTS (SELECT 1 FROM follows f
                        WHERE f.subscriber_id = :subscriber AND f.author_id = p.author_id)
                    """);
            params.addValue("subscriber", Api.positive(query.subscriberId()));
        }
        if (query.beforeId() != null) {
            sql.append(" AND p.id < :before");
            params.addValue("before", Api.positive(query.beforeId()));
        }
        sql.append(" ORDER BY p.id DESC LIMIT :limit OFFSET :offset");
        return namedDb.query(sql.toString(), params, POST);
    }

    public void follow(long subscriberId, long authorId) {
        db.update("""
                INSERT INTO follows (subscriber_id, author_id) VALUES (?, ?)
                ON CONFLICT (subscriber_id, author_id) DO NOTHING
                """, subscriberId, authorId);
    }

    public void unfollow(long subscriberId, long authorId) {
        db.update("DELETE FROM follows WHERE subscriber_id = ? AND author_id = ?",
                Api.positive(subscriberId), Api.positive(authorId));
    }

    public List<Long> following(long id) {
        return db.queryForList("SELECT author_id FROM follows WHERE subscriber_id = ? ORDER BY author_id",
                Long.class, Api.positive(id));
    }

    public List<Long> followers(long id) {
        return db.queryForList("SELECT subscriber_id FROM follows WHERE author_id = ? ORDER BY subscriber_id",
                Long.class, Api.positive(id));
    }

    private static RuntimeException missing() {
        return Api.failure(HttpStatus.NOT_FOUND, "message_not_found", "Сообщение не найдено");
    }
}
