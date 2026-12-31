"use client";

import { useEffect, useEffectEvent, useRef } from "react";
import { useRouter } from "next/navigation";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { PencilOffIcon } from "lucide-react";
import { addressOf, toItemKind } from "@/components/item-kinds";
import { Message } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { withVisit } from "@/features/sharing/visitor/collection/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { SHARED_WITH_ME_KEY } from "../queries";
import { takeJoinKey } from "./join-key";

type JoinedThing = ApiAnswer<"post", "/joined-things">;

/** After "Edit" on a shared page: from now on the thing is in the list of the user, and it opens. */
export function JoinScreen() {
    const router = useRouter();
    const queryClient = useQueryClient();
    const hasStarted = useRef(false);

    const join = useMutation<JoinedThing | null, ApiError, string | undefined>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: async (key) =>
            key
                ? api.post("/joined-things", undefined, {
                      headers: withVisit(key),
                  })
                : null,
        onSuccess: (thing) => {
            if (!thing) {
                return;
            }

            void queryClient.invalidateQueries({
                queryKey: SHARED_WITH_ME_KEY,
            });
            router.replace(addressOf(toItemKind(thing.kind), thing.itemId));
        },
    });

    const start = useEffectEvent(() => {
        // While we develop, React runs every effect two times, but the key works only once here.
        if (hasStarted.current) {
            return;
        }

        hasStarted.current = true;
        join.mutate(takeJoinKey());
    });

    useEffect(() => start(), []);

    const isKeyMissing = join.data === null;

    if (isKeyMissing || join.error?.code === "VISIT_ENDED") {
        return (
            <NotPossible
                title="Open the link once more"
                text="Then choose “Edit” there. This page does not know anymore which link you opened."
            />
        );
    }

    if (join.error) {
        return (
            <NotPossible
                title="You cannot edit this"
                text={join.error.message}
            />
        );
    }

    return <LoadingIndicator>Opening it for you…</LoadingIndicator>;
}

function NotPossible({ title, text }: { title: string; text: string }) {
    return (
        <Message icon={PencilOffIcon} isBroken title={title} text={text}>
            <ButtonLink href="/shared" size="lg">
                Show what is shared with me
            </ButtonLink>
        </Message>
    );
}
