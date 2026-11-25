package ru.study.social.messages.controller;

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
import ru.study.social.messages.util.Api;
import ru.study.social.messages.client.DirectoryClient;
import ru.study.social.messages.dto.Author;
import ru.study.social.messages.dto.CursorPage;
import ru.study.social.messages.dto.MessageView;
import ru.study.social.messages.dto.TextInput;
import ru.study.social.messages.model.Post;
import ru.study.social.messages.model.PostQuery;
import ru.study.social.messages.service.TimelineService;
import ru.study.social.messages.util.MessageMapper;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1")
class MessageController {
    private final TimelineService timeline;
    private final DirectoryClient users;

    MessageController(TimelineService timeline, DirectoryClient users) {
        this.timeline = timeline;
        this.users = users;
    }

    @PostMapping("/messages")
    ResponseEntity<MessageView> publish(@RequestHeader("X-User-Id") long authorId, @RequestBody TextInput input) {
        String text = Api.required(input.text(), "text", 5000);
        users.requireUser(authorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(MessageMapper.toMessage(timeline.publish(authorId, text)));
    }

    @GetMapping("/messages/{id}")
    MessageView message(@PathVariable long id) {
        return MessageMapper.toMessage(timeline.get(id));
    }

    @PatchMapping("/messages/{id}")
    MessageView edit(@PathVariable long id, @RequestBody TextInput input) {
        return MessageMapper.toMessage(timeline.edit(id, input.text()));
    }

    @DeleteMapping("/messages/{id}")
    ResponseEntity<Void> delete(@PathVariable long id) {
        timeline.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/messages")
    CursorPage all(@RequestParam(name = "author_id", required = false) Long author,
                   @RequestParam(name = "before_id", required = false) Long before,
                   @RequestParam(defaultValue = "20") int limit) {
        return cursor(author, null, before, limit, false);
    }

    @GetMapping("/users/{id}/messages")
    Object byAuthor(@PathVariable long id, @RequestParam(defaultValue = "20") int limit,
                    @RequestParam(defaultValue = "0") int offset) {
        var posts = timeline.list(new PostQuery(id, null, null, versionedLimit(limit), Math.max(offset, 0)));
        return Map.of("items", posts.stream().map(MessageMapper::toMessage).toList());
    }

    @GetMapping("/messages/feed")
    CursorPage cursorFeed(@RequestHeader("X-User-Id") long id,
                          @RequestParam(name = "before_id", required = false) Long before,
                          @RequestParam(defaultValue = "20") int limit) {
        return cursor(null, id, before, limit, true);
    }

    @GetMapping("/feed")
    Object offsetFeed(@RequestHeader("X-User-Id") long id, @RequestParam(defaultValue = "20") int limit,
                      @RequestParam(defaultValue = "0") int offset) {
        int size = versionedLimit(limit);
        int skip = Math.max(offset, 0);
        var posts = timeline.list(new PostQuery(null, id, null, size, skip));
        var authors = lookupAuthors(posts);
        var items = posts.stream().map(post -> MessageMapper.toFeedItem(post, authors.get(post.authorId()))).toList();
        return Map.of("items", items, "limit", size, "offset", skip);
    }

    @PutMapping("/users/me/following/{target}")
    ResponseEntity<Void> follow(@RequestHeader("X-User-Id") long id, @PathVariable long target) {
        if (Api.positive(id) == Api.positive(target)) {
            throw Api.failure(HttpStatus.BAD_REQUEST, "self_subscription", "Нельзя подписаться на себя");
        }
        users.requireUser(id);
        users.requireUser(target);
        timeline.follow(id, target);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/me/following/{target}")
    ResponseEntity<Void> unfollow(@RequestHeader("X-User-Id") long id, @PathVariable long target) {
        timeline.unfollow(id, target);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/subscriptions/my")
    Map<String, List<Long>> mySubscriptions(@RequestHeader("X-User-Id") long id) {
        return Map.of("items", timeline.following(id));
    }

    @GetMapping("/subscribers/my")
    Map<String, List<Long>> mySubscribers(@RequestHeader("X-User-Id") long id) {
        return Map.of("items", timeline.followers(id));
    }

    @GetMapping("/users/{id}/following")
    Object following(@PathVariable long id) {
        return authorList(timeline.following(id));
    }

    @GetMapping("/users/{id}/followers")
    Object followers(@PathVariable long id) {
        return authorList(timeline.followers(id));
    }

    private Object authorList(List<Long> ids) {
        var authors = users.authors(ids);
        return Map.of("items", ids.stream().map(authors::get).filter(Objects::nonNull).toList());
    }

    private CursorPage cursor(Long author, Long subscriber, Long before, int limit, boolean enrich) {
        Api.limit(limit);
        var posts = timeline.list(new PostQuery(author, subscriber, before, limit + 1, 0));
        var page = posts.subList(0, Math.min(posts.size(), limit));
        Long next = posts.size() > limit ? page.getLast().id() : null;
        Map<Long, Author> authors = enrich ? lookupAuthors(page) : Map.of();
        var items = page.stream().map(post -> MessageMapper.toPostView(post, authors.get(post.authorId()))).toList();
        return new CursorPage(items, next, limit);
    }

    private Map<Long, Author> lookupAuthors(List<Post> posts) {
        return users.authors(posts.stream().map(Post::authorId).toList());
    }

    private static int versionedLimit(int limit) {
        return limit <= 0 ? 20 : Math.min(limit, 100);
    }
}
