import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { useAccount } from "@/features/account/session/login-watcher";
import {
    findKnown,
    type ImportGroup,
    type ImportResult,
    runImport,
} from "./run-import";

export type Preview = {
    groups: ImportGroup[];
    /** Addresses that the user has already. */
    known: Set<string>;
    unknown: string[];
};

/** First it reads the files, then the user looks at everything, and only then it saves. */
export function useImport() {
    const queryClient = useQueryClient();
    const { id: accountId } = useAccount();
    const [done, setDone] = useState(0);

    const read = useMutation<Preview, Error, File[]>({
        mutationFn: async (files) => {
            // Reading a note needs the whole editor, so it loads only now.
            const { readFiles } = await import("./read-files");
            const { folders, notes, unknown } = await readFiles(
                accountId,
                files,
            );
            const groups = toGroups([
                ...folders.map((folder) => ({ ...folder, notes: [] })),
                ...notes.map((note) => ({
                    name: note.folder,
                    bookmarks: [],
                    notes: [note],
                })),
            ]);
            const known = await findKnown(
                folders.flatMap(({ bookmarks }) =>
                    bookmarks.map(({ url }) => url),
                ),
            );

            return { groups, known, unknown };
        },
        onError: showProblem,
    });

    const save = useMutation<ImportResult, Error, ImportGroup[]>({
        mutationFn: (groups) => {
            setDone(0);

            return runImport(
                queryClient,
                groups,
                read.data?.known ?? new Set(),
                setDone,
            );
        },
        onError: showProblem,
    });

    return {
        read,
        save,
        done,
        startAgain: () => {
            read.reset();
            save.reset();
        },
    };
}

/** Two folders with the same name become one collection. The things without a folder come last. */
export function toGroups(parts: ImportGroup[]): ImportGroup[] {
    const groups = new Map<string, ImportGroup>();

    for (const { name, bookmarks, notes } of parts) {
        const key = name?.toLowerCase() ?? "";
        const group = groups.get(key) ?? { name, bookmarks: [], notes: [] };

        groups.set(key, {
            ...group,
            bookmarks: [...group.bookmarks, ...bookmarks],
            notes: [...group.notes, ...notes],
        });
    }

    return [...groups.values()].sort(
        (one, other) => Number(!one.name) - Number(!other.name),
    );
}

export const sizeOf = ({ bookmarks, notes }: ImportGroup) =>
    bookmarks.length + notes.length;
