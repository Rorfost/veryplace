"use client";

import { PageHeading } from "@/components/page-heading";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ChooseFiles } from "./choose-files";
import { ImportDone } from "./import-done";
import { ImportPreview } from "./import-preview";
import { useImport } from "./use-import";

/** Brings bookmarks and notes from other apps. */
export function ImportScreen() {
    const { read, save, done, startAgain } = useImport();

    return (
        <div className="max-w-3xl">
            <PageHeading>Import</PageHeading>

            <div className="mt-6">
                {save.data ? (
                    <ImportDone result={save.data} onStartAgain={startAgain} />
                ) : read.isPending ? (
                    <LoadingIndicator>Reading your files…</LoadingIndicator>
                ) : read.data ? (
                    <ImportPreview
                        preview={read.data}
                        isSaving={save.isPending}
                        done={done}
                        onSave={save.mutate}
                        onStartAgain={startAgain}
                    />
                ) : (
                    <ChooseFiles onChoose={read.mutate} />
                )}
            </div>
        </div>
    );
}
