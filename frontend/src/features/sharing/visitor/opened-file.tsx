import { DownloadIcon } from "lucide-react";
import { Message } from "@/components/message";
import { buttonVariants } from "@/components/ui/button-variants";
import { FileFacts } from "./file-facts";
import type { OpenedItem } from "./open-shared-item";

type OpenedFileProps = {
    file: NonNullable<OpenedItem["file"]>;
};

/** The browser saves the file now. A broken download can start again without using up another open. */
export function OpenedFile({ file }: OpenedFileProps) {
    return (
        <Message
            icon={DownloadIcon}
            title="Your download starts now"
            text="If nothing happens or the download stops, start it again. This works for 10 minutes. Open the file only if you trust the person who sent you the link."
            takesFocus
        >
            <FileFacts {...file} />

            {/* A normal link, because Next.js would load the file as a page. */}
            <a
                href={file.downloadUrl}
                download
                className={buttonVariants({ variant: "outline", size: "lg" })}
            >
                <DownloadIcon aria-hidden="true" />
                Download again
            </a>
        </Message>
    );
}
