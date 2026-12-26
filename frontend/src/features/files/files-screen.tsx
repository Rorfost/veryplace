"use client";

import { PageHeading } from "@/components/page-heading";
import { FileList } from "./file-list";
import { FilesOff } from "./files-off";
import { useFileStorage } from "./queries";
import { UploadCard } from "./upload/upload-card";

/** Takes new files, and finds the ones from before. */
export function FilesScreen() {
    const storage = useFileStorage();
    const areFilesOff = storage.data?.enabled === false;

    return (
        <>
            <PageHeading>Files</PageHeading>

            <div className="mt-6 max-w-3xl">
                {areFilesOff ? <FilesOff /> : <UploadCard />}
            </div>

            <section aria-label="Your files" className="mt-10 max-w-3xl">
                <FileList canDownload={!areFilesOff} storage={storage.data} />
            </section>
        </>
    );
}
