package ua.store.io;

import java.util.List;

public record LoadResult(int totalRead, int added, List<String> rejected) {

    public LoadResult {
        rejected = rejected == null ? List.of() : List.copyOf(rejected);
    }

    public int rejectedCount() {
        return rejected.size();
    }
}
