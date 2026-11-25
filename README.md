# Пользователи и сообщения

Java 21 · Spring Boot · Spring MVC / JDBC · PostgreSQL 17 · Docker Compose

## Запуск


```sh
docker compose up --build --wait
docker compose ps
```

| Сервис | Адрес | Проверка готовности |
| --- | --- | --- |
| User Service | `http://localhost:9000` | `GET /api/v1/health` |
| Message Service | `http://localhost:9001` | `GET /api/v1/health` |

Порты публикуются на `127.0.0.1`. Если они заняты, задайте `USER_PORT` и `MESSAGE_PORT` в окружении или в файле `.env` в корне. Внутри сети Compose Message Service использует адрес `http://user-service:9000`.

```sh
docker compose logs -f
docker compose down
```

## Базы данных

| Сервис | Контейнер PostgreSQL | База | Пользователь | Том |
| --- | --- | --- | --- | --- |
| User Service | `users-db` | `users_db` | `users_app` | `users-postgres-data` |
| Message Service | `messages-db` | `messages_db` | `messages_app` | `messages-postgres-data` |


### User Service · порт 9000

| Метод | Путь | Назначение |
| --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Создать профиль с ролью `subscriber`, `201`. Передайте `firstname`, `lastname` и `email`. По желанию добавьте `phone` или `phone_number`. |
| `POST` | `/api/v1/auth/login` | Маршрут входа возвращает `501`. |
| `GET` | `/api/v1/users/me` | Получить профиль **ID**. |
| `PATCH` | `/api/v1/users/me` | Обновить поля профиля **ID**. Передайте только изменяемые поля. Пустая строка очищает телефон. |
| `GET` | `/api/v1/users/{id}` | Получить публичные данные профиля. |
| `GET` | `/api/v1/users?role=producer&page=1&limit=20` | Выбрать профили по роли. Ответ содержит `items`, `page` и `limit`. |
| `DELETE` | `/api/v1/users/{id}` | Удалить профиль и его привязки к ролям. Сообщения остаются в Message Service. |
| `GET` | `/api/v1/roles` | Получить справочник ролей `guest`, `subscriber`, `producer`, `admin` и `administrator`. |
| `GET` | `/api/v1/users/{id}/roles` | Получить роли профиля. |
| `PUT` | `/api/v1/users/{id}/roles/{role}` | Добавить роль по имени из пути. |
| `DELETE` | `/api/v1/users/{id}/roles/{role}` | Убрать роль у профиля. |

### Message Service · порт 9001

| Метод | Путь | Назначение |
| --- | --- | --- |
| `POST` | `/api/v1/messages` | Опубликовать сообщение от **ID**, `201`. Тело `{"text":"…"}`, до 5000 символов. |
| `GET` | `/api/v1/messages/{id}` | Получить сообщение. |
| `PATCH` | `/api/v1/messages/{id}` | Изменить текст сообщения. Тело `{"text":"…"}`. |
| `DELETE` | `/api/v1/messages/{id}` | Пометить сообщение удалённым. Оно исчезает из списков и ленты. |
| `GET` | `/api/v1/messages` | Получить общую ленту или сообщения автора через `author_id`. |
| `GET` | `/api/v1/users/{id}/messages` | Получить сообщения автора с пагинацией по смещению. |
| `GET` | `/api/v1/feed` | Получить ленту подписок **ID** с пагинацией по смещению. |
| `GET` | `/api/v1/messages/feed` | Получить ленту подписок **ID** с курсорной пагинацией. |
| `PUT` | `/api/v1/users/me/following/{id}` | Подписать **ID** на указанный профиль. Повторный запрос сохраняет одну подписку. |
| `DELETE` | `/api/v1/users/me/following/{id}` | Удалить подписку **ID** на указанный профиль. |
| `GET` | `/api/v1/users/{id}/following` | Получить публичные карточки авторов, на которых подписан профиль. |
| `GET` | `/api/v1/users/{id}/followers` | Получить публичные карточки подписчиков профиля. |
| `GET` | `/api/v1/subscriptions/my` | Получить список ID авторов, на которых подписан **ID**. |
| `GET` | `/api/v1/subscribers/my` | Получить список ID подписчиков **ID**. |

`/api/v1/messages` и `/api/v1/messages/feed` принимают `limit` от 1 до 100 (по умолчанию 20) и `before_id`. Если есть ещё записи, подставьте `next` из ответа в `before_id` следующего запроса. `/api/v1/feed` и `/api/v1/users/{id}/messages` используют `limit` и `offset` с начальными значениями 20 и 0.

Лента показывает свежие сообщения первыми. Если профиль автора удалён или User Service временно недоступен, лента по-прежнему возвращает текст и время публикации. Поле `author` в таких записях отсутствует.


## Структура проекта

```text
.
├── compose.yaml       # Два приложения и две базы PostgreSQL
├── pom.xml            # Общая сборка Maven
├── user-service/      # Профили, роли и собственный Dockerfile
└── message-service/   # Сообщения, подписки, лента и собственный Dockerfile
```

