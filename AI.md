# Робота з AI

## Якщо ви користувалися AI

**Інструменти й промпти** (ключові — дослівно):
Користувався ChatGPT. Промпт: `"допоможи з 7 лабою: Jetty 12 ApiServer, ProductServlet і OrderServlet, JsonSupport, ErrorHandlingFilter з ApiError, фільтр логування і потокобезпечний GenericRepository"`.

**Що AI зробив неправильно або не так, як вимагає завдання, і як ви це помітили:**
Спочатку AI поставив `ErrorHandlingFilter` перед `RequestLoggingFilter`, через що фільтр логування не бачив статус 500 при непередбачених помилках, а для 404 на `/api/unknown` залишав стандартну HTML-сторінку Jetty. Також у `GenericRepository.add` він робив окремі `containsKey` і `put`, що ламалося при паралельних `POST`. Помітив це під час аналізу порядку фільтрів та перевірки умови щодо багатопотоковості.

**Що виправили самостійно і чому:**
Поставив `RequestLoggingFilter` першим, додав `NotFoundServlet` на `/` для повернення `ApiError` 404 у JSON, перевів `GenericRepository` на `ConcurrentHashMap` з атомарними `putIfAbsent` та `replace`, додав shutdown hook у `Main` і написав 14 інтеграційних тестів у `Lab7ApiTest`.
