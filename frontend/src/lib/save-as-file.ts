/** Gives something from this page to the user as a download. */
export function saveAsFile(content: Blob, name: string) {
    const address = URL.createObjectURL(content);
    const link = document.createElement("a");

    link.href = address;
    link.download = name;
    link.click();

    URL.revokeObjectURL(address);
}
