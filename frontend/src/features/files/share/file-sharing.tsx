import { useState } from "react";
import type { SavedFile } from "../queries";
import { FileLink } from "./file-link";
import { ShareFileSection } from "./share-file-section";

/** A form to share a private file, or everything about the link of a shared one. */
export function FileSharing({ file }: { file: SavedFile }) {
    // The button that the user pressed goes away, so the focus moves to what takes its place.
    const [lastStep, setLastStep] = useState<"share" | "stop">();

    if (file.share) {
        return (
            <FileLink
                fileId={file.id}
                share={file.share}
                takesFocus={lastStep === "share"}
                onStop={() => setLastStep("stop")}
            />
        );
    }

    return (
        <ShareFileSection
            fileId={file.id}
            takesFocus={lastStep === "stop"}
            onShare={() => setLastStep("share")}
        />
    );
}
