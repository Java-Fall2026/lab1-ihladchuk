# Робота з AI

## Якщо ви користувалися AI

**Інструменти й промпти** (ключові — дослівно):
Користувався ChatGPT. Промпт: `"допоможи з 3 лабою на java: checked InvalidDataException, читання data/products.csv через try-with-resources, SLF4J логування і тести на JUnit 5"`.

**Що AI зробив неправильно або не так, як вимагає завдання, і як ви це помітили:**
У `parseLine` AI написав `catch (NumberFormatException | IllegalArgumentException e)`, але це не скомпілювалося, бо `NumberFormatException` наслідує `IllegalArgumentException`. А ще в тестах він читав файл прямо з `data/products.csv` замість тимчасового файлу. Помітив це після перевірки компіляції і перечитування умови, де сказано не зав'язувати тести на папку `data/`.

**Що виправили самостійно і чому:**
У `parseLine` залишив один `catch (IllegalArgumentException e)` із передачею `cause` у `InvalidDataException`, а `multi-catch` переніс у `load` на `InvalidPathException | IOException | SecurityException`. Для тестів використав `@TempDir` у JUnit 5, щоб вони працювали автономно від `data/products.csv`, і налаштував три рівні логування через SLF4J/Logback.
