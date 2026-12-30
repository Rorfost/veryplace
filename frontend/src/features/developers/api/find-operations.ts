import type { Operation } from "./contract";

/** What the search needs in the browser. */
export type ShortOperation = Pick<
    Operation,
    "id" | "chapter" | "method" | "path" | "summary"
>;

/** "/notes/0190…" fits to "/notes/{noteId}". */
function isAddressOf(typed: string, path: string) {
    const typedParts = typed.split("?")[0].split("/");
    const parts = path.split("/");

    return (
        typedParts.length === parts.length &&
        parts.every(
            (part, index) => part.startsWith("{") || part === typedParts[index],
        )
    );
}

/** Every word must be somewhere. A whole address, also with a real ID in it, finds its operation. */
export function findOperations(
    operations: ShortOperation[],
    search: string,
): ShortOperation[] {
    const words = search.trim().toLowerCase().split(/\s+/).filter(Boolean);
    const address = search
        .trim()
        .split(/\s+/)
        .map((word) => word.replace(/^(https?:\/\/[^/]+)?\/api\/v1/, ""))
        .find((word) => word.startsWith("/"));
    const method = words[0]?.toUpperCase();

    if (address) {
        const exact = operations.filter(({ path }) =>
            isAddressOf(address, path),
        );
        // "/notes/import" is better than "/notes/{noteId}".
        const best = exact.filter(({ path }) => path === address);
        const found = best.length > 0 ? best : exact;
        const withMethod = found.filter(
            (operation) => operation.method === method,
        );

        if (found.length > 0) {
            return withMethod.length > 0 ? withMethod : found;
        }
    }

    return operations.filter(({ method, path, summary, id }) => {
        const text = `${method} ${path} ${summary} ${id}`.toLowerCase();

        return words.every((word) => text.includes(word));
    });
}
