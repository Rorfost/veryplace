/** The names between { and } in an address of the API. */
type IdName<Path extends string> =
    Path extends `${string}{${infer Name}}${infer Rest}`
        ? Name | IdName<Rest>
        : never;

/**
 * Puts IDs into an address, such as withIds("/sessions/{sessionId}", { sessionId }).
 *
 * For TypeScript, the result is still the address from the API contract. This is how "api" knows
 * its fields and its answer.
 */
export function withIds<Path extends string>(
    path: Path,
    ids: Record<IdName<Path>, string>,
) {
    return path.replace(/\{(\w+)\}/g, (_, name: IdName<Path>) =>
        encodeURIComponent(ids[name]),
    ) as Path;
}
