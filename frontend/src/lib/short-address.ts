/** Without the "https://", which nobody needs to read. */
export function withoutScheme(url: string) {
    return url.replace(/^https?:\/\//, "").replace(/\/$/, "");
}
