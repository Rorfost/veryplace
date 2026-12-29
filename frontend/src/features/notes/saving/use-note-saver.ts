import { useEffect, useState, useSyncExternalStore } from "react";
import {
    MutationObserver,
    type QueryClient,
    useQueryClient,
} from "@tanstack/react-query";
import { useAccount } from "@/features/account/session/login-watcher";
import { showProblem } from "@/components/show-problem";
import { putInto, reloadCollections } from "@/features/collections/mutations";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { saveBeforeLogout } from "@/lib/private-storage";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { reloadFolders } from "@/features/groups/group-queries";
import { showNote } from "../note-cache";
import { loadNote, type Note, type NoteGroups, noteKey } from "../queries";
import { deleteDraft, saveDraft } from "./drafts";
import {
    NoteSaver,
    type SaverHelpers,
    type SaverStart,
    type WrittenNote,
} from "./note-saver";
import { type NoteText, toSavedTitle } from "./note-text";

/** Saves a note while the user writes. "start" matters only at the beginning. */
export function useNoteSaver(noteId: string, start: SaverStart) {
    const queryClient = useQueryClient();
    const { id: accountId } = useAccount();

    const [saver] = useState(() =>
        createNoteSaver(queryClient, accountId, noteId, start),
    );

    useEffect(() => {
        const saveBeforeLeaving = () => void saver.saveNow({ isLeaving: true });

        // A phone may close a tab in the background, and tells nobody.
        const saveInTheBackground = () => {
            if (document.visibilityState === "hidden") {
                saveBeforeLeaving();
            }
        };

        const tryAgain = () => void saver.tryAgain();

        saver.open();
        const forget = saveBeforeLogout(() => saver.saveNow());
        window.addEventListener("pagehide", saveBeforeLeaving);
        window.addEventListener("online", tryAgain);
        // Maybe after a login in another tab.
        window.addEventListener("focus", tryAgain);
        document.addEventListener("visibilitychange", saveInTheBackground);

        return () => {
            forget();
            window.removeEventListener("pagehide", saveBeforeLeaving);
            window.removeEventListener("online", tryAgain);
            window.removeEventListener("focus", tryAgain);
            document.removeEventListener(
                "visibilitychange",
                saveInTheBackground,
            );
            saver.close();
        };
    }, [saver]);

    return {
        saver,
        state: useSyncExternalStore(saver.subscribe, saver.getState),
        title: useSyncExternalStore(saver.subscribe, saver.getTitle),
    };
}

export function createNoteSaver(
    queryClient: QueryClient,
    accountId: string,
    noteId: string,
    start: SaverStart,
) {
    return new NoteSaver(
        start,
        toHelpers(queryClient, accountId, noteId, start.groups),
    );
}

function toHelpers(
    queryClient: QueryClient,
    accountId: string,
    noteId: string,
    groups?: NoteGroups,
): SaverHelpers {
    /** As a mutation, so the whole app notices when the login has ended. */
    const send = <Answer>(request: () => Promise<Answer>) =>
        new MutationObserver(queryClient, {
            mutationFn: request,
            gcTime: FORGET_AT_ONCE,
        }).mutate();

    return {
        create: ({ title, content }, { isLeaving }) =>
            send(() =>
                api.post(
                    "/notes",
                    {
                        id: noteId,
                        title: toSavedTitle(title) ?? undefined,
                        content,
                        folderId: groups?.folderId ?? undefined,
                        tagIds: groups?.tagIds,
                    },
                    { keepalive: isLeaving && isSmall(content) },
                ),
            ),

        write: ({ title, content }, version, { isLeaving }) =>
            send(() =>
                api.patch(
                    withIds("/notes/{noteId}/text", { noteId }),
                    { version, title: toSavedTitle(title), content },
                    { keepalive: isLeaving && isSmall(content) },
                ),
            ),

        loadNewest: async () => {
            const newest = await send(() => loadNote(noteId));
            showNote(queryClient, newest);

            return newest;
        },

        onSaved: (text, written) =>
            showSaved(queryClient, noteId, text, written, groups),

        keepDraft: (text, version) =>
            saveDraft(accountId, { ...text, noteId, version, groups }),

        deleteDraft: () => deleteDraft(accountId, noteId),
    };
}

/** While a page closes, a browser sends only small requests, with 64 KB together. */
const isSmall = (content: object) =>
    new Blob([JSON.stringify(content)]).size < 50_000;

function showSaved(
    queryClient: QueryClient,
    noteId: string,
    { title, content }: NoteText,
    { version, changedAt }: WrittenNote,
    groups?: NoteGroups,
) {
    const old = queryClient.getQueryData<Note>(noteKey(noteId));

    showNote(queryClient, {
        // For a new note.
        pinned: false,
        folderId: null,
        tagIds: [],
        share: null,
        createdAt: changedAt,
        ...groups,
        ...old,
        id: noteId,
        title: toSavedTitle(title),
        content,
        version,
        changedAt,
    });

    if (!old) {
        void reloadFolders(queryClient, "noteFolder");

        if (groups?.collectionId) {
            putInto(groups.collectionId, [{ kind: "NOTE", id: noteId }])
                .then(() => reloadCollections(queryClient))
                .catch(showProblem);
        }
    }
}
