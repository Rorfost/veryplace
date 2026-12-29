import { useEffect, useEffectEvent } from "react";

/** Takes what the user pastes on the page while no text field is in use and no window is open. */
export function usePagePaste(onPaste: (data: DataTransfer) => void) {
    const takePaste = useEffectEvent(onPaste);

    useEffect(() => {
        function paste(event: ClipboardEvent) {
            const isInField =
                event.target instanceof Element &&
                event.target.closest("input, textarea, [contenteditable]");
            const isWindowOpen = document.querySelector(
                "[role=dialog], [role=alertdialog], [role=menu]",
            );

            if (event.clipboardData && !isInField && !isWindowOpen) {
                takePaste(event.clipboardData);
            }
        }

        document.addEventListener("paste", paste);

        return () => document.removeEventListener("paste", paste);
    }, []);
}

/** The files, when the user copied files. A copied table also comes with a picture of it, and then we want the words. */
export function readPastedFiles(data: DataTransfer) {
    const text = data.getData("text/plain");
    const files = [...data.files];

    return !text || files.some(({ name }) => text.includes(name)) ? files : [];
}
