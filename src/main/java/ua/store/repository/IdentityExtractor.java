package ua.store.repository;

@FunctionalInterface
public interface IdentityExtractor<T> {
    String identityOf(T item);
}
