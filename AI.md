# Робота з AI

## Якщо ви користувалися AI

**Інструменти й промпти** (ключові — дослівно):
Користувався ChatGPT. Промпт: `"допоможи з 5 лабою: спадкоємці ProductRepository і OrderRepository від GenericRepository, Comparable, SortOrder, пошук і групування через Stream API"`.

**Що AI зробив неправильно або не так, як вимагає завдання, і як ви це помітили:**
Спочатку AI в `Product.compareTo` віднімав ціни через `(int) (this.price - other.price)`, що небезпечно на дробових значеннях і порушувало узгодженість з `equals`, а в `GenericRepository` відкрив `storage` як `protected`, замість додати публічний метод `streamAll()`. Також у `Main` він розпаковував `Optional` через `isPresent()` і `get()`. Помітив це під час звірки з вимогами та чеклістом ЛР5.

**Що виправили самостійно і чому:**
Залишив поля `GenericRepository` приватними й додав `streamAll()`, `findAllSorted` і `findAllSortedByIdentity(SortOrder)`. У `Product` і `Order` реалізував `Comparable` узгоджено з `equals`, порівняння дробових цін зробив через `Double.compare`/`comparingDouble`, а в `Main` замінив `isPresent() + get()` на `map`, `orElse`, `orElseGet` і `ifPresent`, після чого прогнав усі 12 нових тестів.
