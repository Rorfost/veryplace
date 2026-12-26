const KB = 1024;
const MB = KB * KB;

/** Such as "840 KB" or "1.2 MB". Never "0 KB", because an empty file cannot be here. */
export function fileSize(bytes: number) {
    // From here on, "1024 KB" would be the rounded number.
    if (bytes >= MB - KB / 2) {
        const size = Math.round((bytes / MB) * 10) / 10;

        return `${size} MB`;
    }

    return `${Math.max(1, Math.round(bytes / KB))} KB`;
}
