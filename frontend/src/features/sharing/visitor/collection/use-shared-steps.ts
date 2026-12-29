import { useEffect, useEffectEvent, useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { withTick } from "@/features/collections/steps/with-tick";
import { api, type ApiError } from "@/lib/api-client";
import { withStorage } from "@/lib/storage";
import type { SharedLink } from "../../shared-link";
import {
    type SharedCollection,
    sharedCollectionKey,
    withVisit,
} from "./queries";

const nameOf = (link: SharedLink) => `steps ${Object.values(link).join("/")}`;

const readTicks = (link: SharedLink): string[] =>
    withStorage((storage) =>
        JSON.parse(storage.getItem(nameOf(link)) ?? "[]"),
    ) ?? [];

/** In a browser that blocks the storage, the ticks stay only until the page closes. */
const saveTicks = (link: SharedLink, ticked: string[]) =>
    withStorage((storage) =>
        ticked.length > 0
            ? storage.setItem(nameOf(link), JSON.stringify(ticked))
            : storage.removeItem(nameOf(link)),
    );

type Ticks = { placeIds: string[]; isTicked: boolean };

/**
 * What this visitor ticked off. With a login, the backend remembers it for all devices. Without one,
 * only this browser does, and the next visit with a login takes it over.
 */
export function useSharedSteps(
    link: SharedLink,
    visitKey: string,
    { tickedPlaceIds, things }: SharedCollection,
) {
    const queryClient = useQueryClient();
    const queryKey = sharedCollectionKey(visitKey);
    const [ticksHere, setTicksHere] = useState(() => readTicks(link));
    const isLoggedIn = tickedPlaceIds !== null;

    const send = useMutation<void, ApiError, Ticks>({
        scope: { id: "shared steps" },
        mutationFn: (ticks) =>
            api.put("/shared-collection/ticks", ticks, {
                headers: withVisit(visitKey),
            }),
        // The visitor sees the click at once.
        onMutate: ({ placeIds, isTicked }) =>
            queryClient.setQueryData<SharedCollection>(
                queryKey,
                (collection) =>
                    collection && {
                        ...collection,
                        tickedPlaceIds: placeIds.reduce(
                            (ticked, placeId) =>
                                withTick(ticked, placeId, isTicked),
                            collection.tickedPlaceIds ?? [],
                        ),
                    },
            ),
        onError: () => queryClient.invalidateQueries({ queryKey }),
    });

    function keepHere(ticked: string[]) {
        setTicksHere(ticked);
        saveTicks(link, ticked);
    }

    const takeOver = useEffectEvent(() => {
        if (!isLoggedIn || ticksHere.length === 0) {
            return;
        }

        const placeIds = things
            .map(({ placeId }) => placeId)
            .filter((placeId) => ticksHere.includes(placeId));

        if (placeIds.length === 0) {
            // The owner took all of them out of the collection.
            saveTicks(link, []);
        } else {
            send.mutate(
                { placeIds, isTicked: true },
                { onSuccess: () => keepHere([]) },
            );
        }
    });

    useEffect(() => takeOver(), [isLoggedIn]);

    const ticked = tickedPlaceIds ?? ticksHere;

    function tick(placeId: string, isTicked: boolean) {
        if (isLoggedIn) {
            send.mutate({ placeIds: [placeId], isTicked });
        } else {
            keepHere(withTick(ticksHere, placeId, isTicked));
        }
    }

    return { ticked, tick, isLoggedIn, error: send.error };
}
