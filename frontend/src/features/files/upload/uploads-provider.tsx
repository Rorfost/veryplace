"use client";

import {
    createContext,
    use,
    useEffect,
    useState,
    useSyncExternalStore,
} from "react";
import { useQueryClient } from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { toast } from "@/components/ui/toast";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { countOf } from "@/lib/count-of";
import { ACCOUNT_KEY } from "@/lib/query-client";
import { putInto, reloadCollections } from "@/features/collections/mutations";
import { FILES_KEY } from "../queries";
import { createUploadQueue, type UploadQueue } from "./upload-queue";

const UploadsContext = createContext<UploadQueue | null>(null);

/** Around all private pages, so an upload goes on while the user opens another one. */
export function UploadsProvider({ children }: { children: React.ReactNode }) {
    const queryClient = useQueryClient();

    const [queue] = useState(() => {
        /** The files since the last message, for "Undo". */
        let savedIds: string[] = [];

        async function undo(fileIds: string[]) {
            try {
                await Promise.all(
                    fileIds.map((fileId) =>
                        api.delete(withIds("/files/{fileId}", { fileId })),
                    ),
                );
            } catch (error) {
                showProblem(error as Error);
            }

            void queryClient.invalidateQueries({ queryKey: FILES_KEY });
            void reloadCollections(queryClient);
        }

        return createUploadQueue({
            send: async (file, options, collectionId) => {
                const { id } = await api.upload("/files", file, options);
                savedIds.push(id);

                if (collectionId) {
                    await putIntoCollection(collectionId, id);
                }
            },

            onSaved: () => {
                void queryClient.invalidateQueries({ queryKey: FILES_KEY });
                void reloadCollections(queryClient);
            },

            onError: ({ status }) => {
                // When the login has ended, the server can also close the connection before it has
                // the whole file. Then the browser does not get the answer.
                if (status === 401 || status === 0) {
                    void queryClient.invalidateQueries({
                        queryKey: ACCOUNT_KEY,
                        exact: true,
                    });
                }
            },

            onEnd: (result) => {
                const fileIds = savedIds;
                savedIds = [];
                showResult(result, () => void undo(fileIds));
            },
        });
    });

    const isUploading = useSyncExternalStore(
        queue.subscribe,
        () => queue.getState().current !== null,
        () => false,
    );

    useEffect(() => {
        if (!isUploading) {
            return;
        }

        // The browser then asks the user before it closes the page.
        const askFirst = (event: BeforeUnloadEvent) => event.preventDefault();

        window.addEventListener("beforeunload", askFirst);

        return () => window.removeEventListener("beforeunload", askFirst);
    }, [isUploading]);

    return <UploadsContext value={queue}>{children}</UploadsContext>;
}

/** What is on its way, and what the user can do with it. */
export function useUploads() {
    const queue = use(UploadsContext);

    if (!queue) {
        throw new Error("useUploads needs a page that is inside (app)");
    }

    const state = useSyncExternalStore(
        queue.subscribe,
        queue.getState,
        queue.getState,
    );

    return { ...state, queue };
}

/** The file is already saved. So this problem must not look like a failed upload, or the user saves it twice. */
async function putIntoCollection(collectionId: string, fileId: string) {
    try {
        await putInto(collectionId, [{ kind: "FILE", id: fileId }]);
    } catch (error) {
        toast.add({
            type: "error",
            title: "The file is saved, but not in the collection",
            description: (error as Error).message,
        });
    }
}

/** The user can be on another page when it ends. */
function showResult(
    { saved, failed }: { saved: number; failed: number },
    onUndo: () => void,
) {
    if (failed > 0) {
        // These pages already show which ones, and why.
        if (
            /^\/(files$|dashboard$|collections\/)/.test(
                window.location.pathname,
            )
        ) {
            return;
        }

        toast.add({
            type: "error",
            title: `${countOf(failed, "file")} could not be uploaded`,
            description: "The page “Files” says why.",
        });

        return;
    }

    toast.add({
        type: "success",
        title: `${countOf(saved, "file")} uploaded`,
        actionProps: { children: "Undo", onClick: onUndo },
    });
}
