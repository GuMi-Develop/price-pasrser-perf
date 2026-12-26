# Парсер цен на товары (вариант 2)

Spring Boot 3, Java 17+, H2, Jsoup, WebClient.

## Запуск
1. Открыть `pom.xml` в IntelliJ IDEA / GigaIDE как проект и дождаться загрузки зависимостей.
2. Запустить `PriceParserApplication` (из консоли: `mvn spring-boot:run`).
3. Запустить в терминале docker: `docker compose up -d`

Настройка не нужна. Порт 8080.

## Проверка
1. Через несколько секунд после запуска планировщик сам соберёт 5 демо-товаров.
2. Открыть http://localhost:8080/answer
3. Сортировка и пагинация: http://localhost:8080/answer?sortBy=price&direction=desc&page=0&size=3
4. POST http://localhost:8080/post с заголовком `Content-Type: application/json`:

```json
{"urls": [
  "http://localhost:8080/demo/products/1",
  "https://books.toscrape.com/catalogue/a-light-in-the-attic_1000/index.html"
]}
```

Вторая ссылка - учебный сайт для парсинга, нужен интернет. Затем открыть `/answer?query=light`.

Параметры `/answer`: `query`, `sortBy` (price, title, publishedAt, updatedAt), `direction`, `page`, `size`.

Консоль H2: http://localhost:8080/h2-console, JDBC URL `jdbc:h2:file:./data/prices`, пользователь `sa`, пароль пустой.

## Выполнение требований
| Требование | Где |
|---|---|
| MVC | контроллеры, сервисы, `Product` и репозиторий; представление - JSON |
| Свой ExecutorService | `AppConfig` |
| Запуск по расписанию | `ParsingScheduler` (раз в 60 с) |
| Потокобезопасные структуры | `ParsingService`: `ConcurrentHashMap.newKeySet()` |
| H2 | `Product`, `ProductRepository` |
| parallelStream | `AnswerService` |
| WebFlux | `WebClient` в `ParsingService` |

## Ограничения
- Цена берётся из JSON-LD, микроразметки, meta-тегов или вёрстки books.toscrape.com. Валюта не хранится, поэтому сортировка по цене имеет смысл в пределах одной валюты.
- Ozon и другие крупные маркетплейсы блокируют ботов и часто подгружают цену через JavaScript.
- Дата публикации равна `null`, если сайт её не указывает.

## Производительность
Мониторинг: `docker compose up -d` (нужен Docker, Linux). Порядок замеров и анализ в `REPORT.md`.
