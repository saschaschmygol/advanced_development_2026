package ru.study.social.messages.util;

import ru.study.social.messages.dto.Author;
import ru.study.social.messages.dto.FeedItem;
import ru.study.social.messages.dto.MessageView;
import ru.study.social.messages.dto.PostView;
import ru.study.social.messages.model.Post;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

public final class MessageMapper {
    private MessageMapper() {}

    public static MessageView toMessage(Post post) {
        return new MessageView(post.id(), post.text(), post.authorId(),
                LocalDateTime.ofInstant(post.createdAt(), ZoneOffset.UTC));
    }

    public static FeedItem toFeedItem(Post post, Author author) {
        return new FeedItem(post.id(), post.text(), author,
                LocalDateTime.ofInstant(post.createdAt(), ZoneOffset.UTC));
    }

    public static PostView toPostView(Post post, Author author) {
        return new PostView(post.id(), post.authorId(), post.text(), author, post.createdAt(), post.updatedAt());
    }
}
