package ua.store.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.exception.DuplicateIdentityException;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class GenericRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final Class<T> type;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> storage = new LinkedHashMap<>();

    public GenericRepository(Class<T> type, IdentityExtractor<T> extractor) {
        if (type == null || extractor == null) {
            log.error("Repository initialization failed: type and extractor must not be null");
            throw new IllegalArgumentException("Repository type and extractor must not be null");
        }
        this.type = type;
        this.extractor = extractor;
    }

    public void add(T item) {
        String identity = extractValidIdentity(item);
        if (storage.containsKey(identity)) {
            log.warn("Duplicate {} rejected: '{}'", type.getSimpleName(), identity);
            throw new DuplicateIdentityException(
                    type.getSimpleName() + " with identity '" + identity + "' already exists");
        }
        storage.put(identity, item);
        log.info("Added {} with identity '{}'", type.getSimpleName(), identity);
    }

    public boolean addIfAbsent(T item) {
        String identity = extractValidIdentity(item);
        if (storage.containsKey(identity)) {
            log.warn("Duplicate {} ignored in addIfAbsent: '{}'", type.getSimpleName(), identity);
            return false;
        }
        storage.put(identity, item);
        log.info("Added {} with identity '{}'", type.getSimpleName(), identity);
        return true;
    }

    public void addAll(Collection<? extends T> items) {
        if (items == null) {
            log.error("Cannot add null collection to {} repository", type.getSimpleName());
            throw new IllegalArgumentException("Items collection must not be null");
        }
        for (T item : items) {
            add(item);
        }
    }

    public static <T> void copyAll(
            GenericRepository<? extends T> source,
            GenericRepository<? super T> target) {
        if (source == null || target == null) {
            throw new IllegalArgumentException("Source and target repositories must not be null");
        }
        for (T item : source.findAll()) {
            target.addIfAbsent(item);
        }
    }

    public boolean removeByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.warn("Cannot remove {}: identity is blank", type.getSimpleName());
            return false;
        }
        T removed = storage.remove(identity);
        if (removed == null) {
            log.warn("{} with identity '{}' not found for removal", type.getSimpleName(), identity);
            return false;
        }
        log.info("Removed {} with identity '{}'", type.getSimpleName(), identity);
        return true;
    }

    public Optional<T> findByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(storage.get(identity));
    }

    public List<T> findAll() {
        return List.copyOf(storage.values());
    }

    public int size() {
        return storage.size();
    }

    private String extractValidIdentity(T item) {
        if (item == null) {
            log.error("Cannot add null {} to repository", type.getSimpleName());
            throw new IllegalArgumentException(type.getSimpleName() + " must not be null");
        }
        String identity = extractor.identityOf(item);
        if (identity == null || identity.isBlank()) {
            log.error("Cannot add {} with blank identity", type.getSimpleName());
            throw new IllegalArgumentException(type.getSimpleName() + " identity must not be blank");
        }
        return identity;
    }
}
