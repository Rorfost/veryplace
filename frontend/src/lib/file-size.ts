const KB = 1024;
const MB = KB * KB;
const GB = MB * KB;

/** Such as "840 KB", "1.2 MB" or "2.5 GB". Only nothing at all is "0 KB". */
export function fileSize(bytes: number) {
    if (bytes === 0) {
        return "0 KB";
    }

    // From here on, "1024 MB" would be the rounded number.
    if (bytes >= GB - MB / 20) {
        return `${withOneDigit(bytes / GB)} GB`;
    }

    if (bytes >= MB - KB / 2) {
        return `${withOneDigit(bytes / MB)} MB`;
    }

    return `${Math.max(1, Math.round(bytes / KB))} KB`;
}

function withOneDigit(size: number) {
    return Math.round(size * 10) / 10;
}
