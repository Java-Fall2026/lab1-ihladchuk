# Робота з AI

## Якщо ви користувалися AI

**Інструменти й промпти** (ключові — дослівно):
Користувався ChatGPT. Промпт: `"допоможи з 4 лабою на java: GenericRepository<T> з IdentityExtractor, DuplicateIdentityException, тестами JUnit 5 і SearchBenchmark на 100000 елементів"`.

**Що AI зробив неправильно або не так, як вимагає завдання, і як ви це помітили:**
Спочатку AI в `findAll()` повернув `new ArrayList<>(storage.values())`, через що можна було змінити список, а в `findByIdentity` кидав виняток замість `Optional.empty()`. А ще в `SearchBenchmark` він брав `repo.findAll()` всередині циклу вимірювання і не робив прогін на прогрів, тому замірялося б копіювання списку. Помітив це, коли перечитував вимоги до `findAll`, `Optional` та бенчмарку.

**Що виправили самостійно і чому:**
Зробив `findAll()` через `List.copyOf(storage.values())`, `findByIdentity` повертає `Optional`, додав wildcard `? extends T` у `addAll` та `copyAll`, а в `SearchBenchmark` виніс `findAll()` до замірів, додав прогрів і взяв медіану з 9 прогонів. Перевірив усі сценарії запуском `Main`, `SearchBenchmark` і 9 нових тестів для репозиторію.
