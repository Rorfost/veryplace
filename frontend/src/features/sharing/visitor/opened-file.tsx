import { DownloadIcon } from "lucide-react";
import { Message } from "@/components/message";
import { DownloadLink } from "@/components/ui/download-link";
import { SaveButton } from "@/features/saving/save-button";
import { FileFacts } from "./file-facts";
import type { OpenedItem } from "./open-shared-item";

type OpenedFileProps = {
    file: NonNullable<OpenedItem["file"]>;
    /** Only when the visitor can save a copy. */
    saveKey: string | null;
};

/** The browser saves the file now. A broken download can start again without using up another open. */
export function OpenedFile({ file, saveKey }: OpenedFileProps) {
    return (
        <Message
            icon={DownloadIcon}
            title="Your download starts now"
            text="If nothing happens or the download stops, start it again. This works for 10 minutes. Open the file only if you trust the person who sent you the link."
            takesFocus
        >
            <FileFacts {...file} />

            <DownloadLink
                href={file.downloadUrl}
                label="Download again"
                variant="outline"
                size="lg"
            />
            {saveKey && (
                <SaveButton
                    source={{ visitKey: saveKey }}
                    name={file.name}
                    size="lg"
                />
            )}
        </Message>
    );
}
