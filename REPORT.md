# Анализ производительности

## 1. Порядок замеров
1. `docker compose up -d`, затем запустить приложение.
2. `curl -X POST "http://localhost:8080/seed?count=10000"`
3. `jmeter -n -t load/load.jmx -l result.jtl -e -o jmeter-report`
4. Grafana: http://localhost:3000, дашборд Price parser. Jaeger: http://localhost:16686, сервис price-parser.
5. JMH: в панели Maven выполнить `mvn test-compile exec:exec`.
6. VisualVM: подключиться к процессу; Sampler (CPU, Memory), Monitor (Heap Dump), Threads (Thread Dump).

Actuator: `/actuator/health`, `/info`, `/metrics`, `/metrics/http.server.requests`, `/threaddump`, `/heapdump`.

## 2. JVM
VM options: `-Xms512m -Xmx512m -XX:+UseG1GC -Xlog:gc*:file=gc.log`

## 3. Изменения
| Проблема | Было | Стало |
|---|---|---|
| N+1 при сохранении | SELECT на каждый URL | один `findByUrlIn` на пачку |
| Индексы | только уникальный по url | индексы по полям сортировки |
| Аллокации | `toLowerCase` на каждую запись | `regionMatches` |
| Чтение списка | все записи в память | `/answer/db` читает одну страницу |

## 4. Сложность и структуры данных
- `/answer`: фильтр O(n), сортировка O(n log n), память O(n).
- `/answer/db`: поиск по B-дереву индекса и чтение страницы, примерно O(log n + offset + size).
- `inProgress`: `ConcurrentHashMap.newKeySet()`, атомарный `add` за O(1) в среднем без общей блокировки; `synchronizedSet` блокирует всё множество на каждой операции.

## 5. Bounded contexts
- `parsing`: загрузка страниц, разбор, расписание.
- `catalog`: хранение и выдача товаров, своя модель и транзакции.
- `demo`: учебный магазин.

Контекст parsing передаёт данные в catalog только через `ParsedProduct` и `ProductCatalog`. Это модульный монолит: при необходимости контексты выносятся в отдельные сервисы.

## 6. Результаты (заполнить после замеров)
| Эндпоинт | Samples | Average, мс | p95, мс | Throughput, /с | Error % |
|---|---|---|---|---|---|
| /answer | | | | | |
| /answer/db | | | | | |

| Бенчмарк JMH | pages | мкс/операция | B/операция |
|---|---|---|---|
| forLoop / stream / parallelStream | | | |
| ConcurrentHashMap / synchronizedMap | | | |

GC (частота, паузы), крупнейшие объекты в heap dump, thread dump, выводы: заполнить по замерам.
