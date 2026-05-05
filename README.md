# Cultural Center Server (Java 17)

Каркас серверного приложения для клиент-серверной системы управления культурным центром.

## Архитектура

- `network` — TCP сервер (`ServerSocket`), пул потоков (`ExecutorService`), обработчик клиента (`ClientHandler`)
- `controller` — маршрутизация/обработка запросов
- `service` — бизнес-логика (пока заглушка)
- `repository` — доступ к данным/БД (пока заглушка)
- `model` — сущности и модели протокола (`Request`/`Response`)

## Протокол обмена

- TCP
- Формат: **NDJSON** (одна JSON-строка = один запрос/ответ)

Пример запроса:

```json
{"requestId":"1","action":"ping","payload":{}}
```

Пример ответа:

```json
{"requestId":"1","success":true,"data":{"pong":true}}
```

## Запуск

```bash
mvn test
```

```bash
mvn -q exec:java -Dexec.mainClass=ru.culturalcenter.App
```

