package ua.store.io;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.exception.DuplicateIdentityException;
import ua.store.repository.GenericRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class DataLoader {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private DataLoader() {
    }

    public static <T> LoadResult load(
            Path file,
            FileStorage<T> storage,
            GenericRepository<T> repository) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            return load(file, storage, repository, factory.getValidator());
        }
    }

    public static <T> LoadResult load(
            Path file,
            FileStorage<T> storage,
            GenericRepository<T> repository,
            Validator validator) {
        if (storage == null || repository == null || validator == null) {
            throw new IllegalArgumentException("Storage, repository and validator must not be null");
        }
        List<T> items;
        try {
            items = storage.load(file);
        } catch (IOException | IllegalArgumentException e) {
            log.error("Failed to read data file {}: {}", file, e.getMessage(), e);
            return new LoadResult(0, 0, List.of("File read error [" + file + "]: " + e.getMessage()));
        }

        int added = 0;
        List<String> rejected = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            int recordNumber = i + 1;
            T item = items.get(i);
            if (item == null) {
                String reason = "Record #" + recordNumber + ": null entry";
                rejected.add(reason);
                log.warn("Rejected {} from {}", reason, file.getFileName());
                continue;
            }
            Set<ConstraintViolation<T>> violations = validator.validate(item);
            if (!violations.isEmpty()) {
                String details = violations.stream()
                        .map(DataLoader::formatViolation)
                        .sorted()
                        .collect(Collectors.joining("; "));
                String reason = "Record #" + recordNumber + " [" + details + "]";
                rejected.add(reason);
                log.warn("Rejected record #{} from {}: {}", recordNumber, file.getFileName(), details);
                continue;
            }
            try {
                repository.add(item);
                added++;
            } catch (DuplicateIdentityException | IllegalArgumentException e) {
                rejected.add("Record #" + recordNumber + ": " + e.getMessage());
            }
        }

        log.info("Loaded {}: totalRead={}, added={}, rejected={}",
                file, items.size(), added, rejected.size());
        return new LoadResult(items.size(), added, rejected);
    }

    private static <T> String formatViolation(ConstraintViolation<T> violation) {
        String path = violation.getPropertyPath().toString();
        String field = path.isBlank() ? violation.getRootBeanClass().getSimpleName() : path;
        return field + ": " + violation.getMessage();
    }
}
