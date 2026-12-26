/** Saves a file and stays on this page, also when the server refuses it. */
export function startDownload(address: string) {
    const link = document.createElement("a");

    link.href = address;
    // Without a name here, the browser takes the name that the server sends.
    link.download = "";
    link.click();
}
