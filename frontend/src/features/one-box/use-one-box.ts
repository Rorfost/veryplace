import { useState } from "react";
import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { reloadCollections } from "@/features/collections/mutations";
import { NOTE_LISTS_KEY } from "@/features/notes/queries";
import { LINKS_KEY } from "@/features/sharing/links/queries";
import { TASK_LISTS_KEY } from "@/features/tasks/queries";
import { DASHBOARD_KEY } from "@/lib/query-client";
import { readInput } from "./read-input";
import {
    type AddedThing,
    addThing,
    type NewKind,
    removeThing,
    type Target,
} from "./things";

/** Saves what the user typed or pasted, and remembers it for "Undo". */
export function useOneBox({ collectionId, isOthers }: Target, start = "") {
    const queryClient = useQueryClient();
    const [typed, setTyped] = useState(start);
    const [added, setAdded] = useState<AddedThing[]>([]);
    /** It waits here, because a note is not a good place for a password. */
    const [secret, setSecret] = useState<string>();

    // As a mutation, so the whole app notices when the login has ended.
    const work = useMutation<void, Error, () => Promise<void>>({
        mutationFn: (run) => run(),
        onError: showProblem,
        onSettled: () => reloadLists(queryClient),
    });

    /** One after the other. What does not work comes back into the box. */
    async function saveAll(kind: NewKind, texts: string[]) {
        const saved: AddedThing[] = [];
        const failed: string[] = [];
        let problem: unknown;

        for (const text of texts) {
            try {
                saved.push(
                    await addThing(kind, text, { collectionId, isOthers }),
                );
            } catch (error) {
                failed.push(text);
                problem = error;
            }
        }

        setAdded(saved);

        if (failed.length > 0) {
            setTyped((next) => next || failed.join("\n"));
            throw problem;
        }
    }

    function add(text: string) {
        const input = readInput(text);

        if (!text.trim() || work.isPending) {
            return;
        }

        setTyped("");
        setAdded([]);
        setSecret(input.kind === "secret" ? text.trim() : undefined);

        if (input.kind === "websites") {
            work.mutate(() => saveAll("bookmark", input.addresses));
        } else if (input.kind === "text") {
            work.mutate(() => saveAll("note", [text.trim()]));
        }
    }

    return {
        typed,
        setTyped,
        add,
        isWorking: work.isPending,

        added,
        undo: () =>
            work.mutate(async () => {
                await Promise.all(
                    added.filter(({ isNew }) => isNew).map(removeThing),
                );
                setAdded([]);
            }),
        /** First the new one, so nothing is lost when that does not work. */
        change: (thing: AddedThing, kind: NewKind) =>
            work.mutate(async () => {
                const changed = await addThing(kind, thing.text, {
                    collectionId: thing.collectionId,
                    isOthers: thing.isOthers,
                });
                setAdded([changed]);

                if (thing.isNew) {
                    await removeThing(thing);
                }
            }),

        secret,
        forgetSecret: () => setSecret(undefined),
        saveSecretAsNote: () => {
            work.mutate(() => saveAll("note", [secret!]));
            setSecret(undefined);
        },
    };
}

function reloadLists(queryClient: QueryClient) {
    for (const queryKey of [
        NOTE_LISTS_KEY,
        TASK_LISTS_KEY,
        LINKS_KEY,
        DASHBOARD_KEY,
    ]) {
        void queryClient.invalidateQueries({ queryKey });
    }

    // Also the bookmarks.
    void reloadCollections(queryClient);
}
