import { useEffect } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useAccount } from "@/features/account/session/login-watcher";
import { NOTES_KEY } from "../queries";
import { deleteDraftsOfOthers, findDrafts } from "./drafts";

/** A note that the user just closed still saves itself in this time. */
const WAIT_BEFORE_THE_FIRST_TRY = 1500;

const TRY_AGAIN_AFTER = 30_000;

/**
 * Sends the texts that did not reach VeryPlace before, for example because there was no connection.
 * Returns the ones that still wait, also for a decision of the user. The open note is not one of
 * them, because it saves itself.
 */
export function useUnsentNotes(openNoteId: string) {
    const queryClient = useQueryClient();
    const { id: accountId } = useAccount();

    useEffect(() => deleteDraftsOfOthers(accountId), [accountId]);

    const waiting = () =>
        findDrafts(accountId).filter(({ noteId }) => noteId !== openNoteId);

    const unsent = useQuery({
        queryKey: [...NOTES_KEY, "unsent", accountId, openNoteId],
        queryFn: async ({ signal }) => {
            await wait(WAIT_BEFORE_THE_FIRST_TRY);

            if (waiting().length === 0) {
                return [];
            }

            // It needs the whole editor to compare texts, and almost nobody has an unsent text.
            const { createNoteSaver } = await import("./use-note-saver");

            for (const { noteId, version, groups, ...text } of waiting()) {
                if (signal.aborted) {
                    break;
                }

                const saver = createNoteSaver(queryClient, accountId, noteId, {
                    text,
                    version,
                    groups,
                    isUnsent: true,
                });

                await saver.saveNow();
            }

            return waiting();
        },
        refetchInterval: ({ state }) =>
            state.data?.length ? TRY_AGAIN_AFTER : false,
        gcTime: 0,
    });

    return unsent.data ?? [];
}

const wait = (milliseconds: number) =>
    new Promise((resolve) => setTimeout(resolve, milliseconds));
