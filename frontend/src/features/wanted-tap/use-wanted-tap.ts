import { useEffect, useEffectEvent } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { toast } from "@/components/ui/toast";
import { sayWhatHappens } from "@/features/collections/follow/follow-button";
import { keyOfPlace, sendFollow } from "@/features/collections/follow/queries";
import { sendVote, showVote, VOTES_KEY } from "@/features/votes/queries";
import { sendTake, WORK_KEY } from "@/features/work/queries";
import { takeTap } from "./wanted-tap";

/** After the login: does what the visitor tapped before it. */
export function useWantedTap(visitKey: string, isLoggedIn: boolean) {
    const queryClient = useQueryClient();

    const send = useEffectEvent(async () => {
        const tap = isLoggedIn ? takeTap() : null;

        if (!tap) {
            return;
        }

        // The key of the visit can be a new one, because the page opened again.
        const place = { visitKey };

        try {
            if (tap.kind === "vote") {
                showVote(
                    queryClient,
                    place,
                    await sendVote(place, tap.voteId, tap.choices),
                );
                toast.add({ type: "success", title: "Your vote counts now" });
            } else if (tap.kind === "follow") {
                await sendFollow(place, true);
                void queryClient.invalidateQueries({
                    queryKey: keyOfPlace(place),
                });
                sayWhatHappens();
            } else {
                await sendTake(place, tap.placeId);
                toast.add({ type: "success", title: "You take it" });
            }
        } catch (error) {
            showProblem(error as Error);
        }

        void queryClient.invalidateQueries({ queryKey: VOTES_KEY });
        void queryClient.invalidateQueries({ queryKey: WORK_KEY });
    });

    useEffect(() => void send(), [isLoggedIn]);
}
