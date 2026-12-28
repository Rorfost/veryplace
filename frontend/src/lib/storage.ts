/** Some browsers block storage. Then nothing is saved, and the answer is undefined. */
export function withStorage<T>(action: (storage: Storage) => T) {
    try {
        return action(localStorage);
    } catch {
        return undefined;
    }
}
