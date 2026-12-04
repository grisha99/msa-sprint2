# Отчёт по Задаче 3: GraphQL Federation (Личный кабинет Hotelio)

## Выполненные изменения
1. **Реализован `booking-subgraph` (Java 17 / Spring Boot / Netflix DGS, порт 4001):**
    - Заглушки заменены на реальные gRPC-вызовы к микросервису `booking-service:9090` (из Задания 2).
    - Добавлена проверка прав доступа (ACL): резолверы `userBookings` и `bookingsByUser` проверяют HTTP-заголовок `userid`. Если заголовок отсутствует или не совпадает с запрашиваемым `userId`, возвращается ошибка `Access Denied`.
2. **Реализован `hotel-subgraph` (Java 17 / Spring Boot / Netflix DGS, порт 4002):**
    - Реализована загрузка данных об отелях через REST API монолита (`/api/hotels/{id}`).
    - Устранена проблема **N+1** с помощью `DataLoader` (`HotelBatchLoader` с `@DgsDataLoader`), который группирует идентификаторы отелей и кеширует результаты в рамках одного GraphQL-запроса.
    - Добавлен запрос `hotelsByIds(ids: [ID!]!)` и федеративный резолвер сущности `Hotel`.
3. **Выделен новый сабграф `promocode-subgraph` (Java 17 / Spring Boot / Netflix DGS, порт 4003):**
    - Расширена сущность `Booking` (`extend type Booking @key(fields: "id")`).
    - Настроена директива `@override(from: "booking")` для переопределения поля `discountPercent` с расчётом актуальной скидки через REST API монолита (`/api/promos/{code}`).
    - Добавлено поле `discountInfo` с директивой `@requires(fields: "promoCode")`, а также запросы `validatePromoCode` и `activePromoCodes`.
4. **Обновлён `apollo-gateway` (порт 4000):**
    - Подключены все три сабграфа (`booking`, `hotel`, `promocode`) через `IntrospectAndCompose`.
    - Настроена передача заголовка `userid` от клиента во все подграфы через `RemoteGraphQLDataSource`.