"use client";

import {
    createContext,
    use,
    useEffect,
    useState,
    useSyncExternalStore,
} from "react";
import { useQueryClient } from "@tanstack/react-query";
import { toast } from "@/components/ui/toast";
import { api } from "@/lib/api-client";
import { countOf } from "@/lib/count-of";
import { ACCOUNT_KEY } from "@/lib/query-client";
import { FILES_KEY } from "../queries";
import { createUploadQueue, type UploadQueue } from "./upload-queue";

const UploadsContext = createContext<UploadQueue | null>(null);

/** Around all private pages, so an upload goes on while the user opens another one. */
export function UploadsProvider({ children }: { children: React.ReactNode }) {
    const queryClient = useQueryClient();

    const [queue] = useState(() =>
        createUploadQueue({
            send: (file, options) => api.upload("/files", file, options),

            onSaved: () =>
                void queryClient.invalidateQueries({ queryKey: FILES_KEY }),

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

            onEnd: showResult,
        }),
    );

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

/** The user can be on another page when it ends. */
function showResult({ saved, failed }: { saved: number; failed: number }) {
    if (failed > 0) {
        // The page "Files" already shows which ones, and why.
        if (window.location.pathname === "/files") {
            return;
        }

        toast.add({
            type: "error",
            title: `${countOf(failed, "file")} could not be uploaded`,
            description: "The page “Files” says why.",
        });

        return;
    }

    toast.add({ type: "success", title: `${countOf(saved, "file")} uploaded` });
}
