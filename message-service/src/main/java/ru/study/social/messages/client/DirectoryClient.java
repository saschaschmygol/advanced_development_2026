package ru.study.social.messages.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import ru.study.social.messages.util.Api;
import ru.study.social.messages.dto.Author;

import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class DirectoryClient {
    private static final String USER_PATH = "/api/v1/users/{id}";

    private final RestClient client;

    DirectoryClient(@Value("${USERS_SERVICE_URL:http://localhost:9000}") String address) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.client = RestClient.builder().baseUrl(address).requestFactory(requestFactory).build();
    }

    public void requireUser(long id) {
        try {
            client.get().uri(USER_PATH, Api.positive(id)).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound missing) {
            throw Api.failure(HttpStatus.NOT_FOUND, "user_not_found", "Пользователь не найден");
        } catch (RestClientException unavailable) {
            throw Api.failure(HttpStatus.SERVICE_UNAVAILABLE, "users_unavailable", "Сервис пользователей недоступен");
        }
    }

    public Map<Long, Author> authors(Collection<Long> ids) {
        var result = new LinkedHashMap<Long, Author>();
        for (long id : ids.stream().distinct().toList()) {
            try {
                Author author = client.get().uri(USER_PATH, id).retrieve().body(Author.class);
                if (author != null) {
                    result.put(author.id(), author);
                }
            } catch (HttpClientErrorException.NotFound missing) {
                // A message can outlive the author's profile.
            } catch (RestClientException unavailable) {
                break;
            }
        }
        return result;
    }
}
