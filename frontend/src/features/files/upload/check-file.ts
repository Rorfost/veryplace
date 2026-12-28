/** The backend and "next.config.ts" have the same limit. */
const MAX_BYTES = 20 * 1024 * 1024;

/** Finds what the backend would refuse, so nobody waits for an upload that cannot work. */
export function findProblem(file: File) {
    if (file.size === 0) {
        return "This file is empty.";
    }

    if (file.size > MAX_BYTES) {
        return "This file is larger than 20 MB.";
    }
}
