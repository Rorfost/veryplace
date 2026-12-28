package com.veryplace.export;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

/** Reads all items of a user in small steps, so many items do not fill our memory. */
public final class ExportPages {

    /** Smaller than every ID that we make. */
    private static final UUID START = new UUID(0, 0);

    private ExportPages() {}

    /** @param findAfter finds the next items behind this ID, in the order of their IDs. An empty list is the end */
    public static <T> Stream<T> read(Function<UUID, List<T>> findAfter, Function<T, UUID> idOf) {
        return Stream.iterate(
                        findAfter.apply(START),
                        page -> !page.isEmpty(),
                        page -> findAfter.apply(idOf.apply(page.getLast())))
                .flatMap(List::stream);
    }

    /** For a list that the website shows in pages too. */
    public static <P, T> Stream<T> read(
            Function<UUID, P> findPage, Function<P, List<T>> itemsOf, Function<P, UUID> nextCursorOf) {

        return Stream.iterate(findPage.apply(null), Objects::nonNull, page -> {
                    UUID nextCursor = nextCursorOf.apply(page);

                    return nextCursor == null ? null : findPage.apply(nextCursor);
                })
                .flatMap(page -> itemsOf.apply(page).stream());
    }
}
