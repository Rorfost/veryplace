import { useState } from "react";
import { BellIcon, BellRingIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { LogInToTakePart } from "@/features/wanted-tap/log-in-to-take-part";
import { rememberTap } from "@/features/wanted-tap/wanted-tap";
import type { CollectionPlace } from "../collection-place";
import { useFollow } from "./queries";

type FollowButtonProps = {
    place: CollectionPlace;
    isFollowing: boolean;
    /** False for a visitor without a login. The login comes after the tap. */
    isLoggedIn?: boolean;
};

/** Lets a person get an email when something is new. The owner sees only how many people follow. */
export function FollowButton({
    place,
    isFollowing,
    isLoggedIn = true,
}: FollowButtonProps) {
    const follow = useFollow(place);
    const [needsLogin, setNeedsLogin] = useState(false);
    const Icon = isFollowing ? BellRingIcon : BellIcon;

    function change() {
        if (!isLoggedIn && "visitKey" in place) {
            rememberTap({ kind: "follow", visitKey: place.visitKey });
            setNeedsLogin(true);
            return;
        }

        follow.mutate(!isFollowing, {
            onError: showProblem,
            onSuccess: () =>
                isFollowing
                    ? toast.add({ title: "You do not follow it anymore" })
                    : sayWhatHappens(),
        });
    }

    return (
        <>
            <Button
                variant="outline"
                aria-pressed={isFollowing}
                loading={follow.isPending}
                onClick={change}
            >
                <Icon aria-hidden="true" />
                {isFollowing ? "Following" : "Follow"}
            </Button>
            <LogInToTakePart
                isOpen={needsLogin}
                onClose={() => setNeedsLogin(false)}
                title="Log in to follow this collection"
            />
        </>
    );
}

export const sayWhatHappens = () =>
    toast.add({
        type: "success",
        title: "You follow this collection",
        description:
            "When something is new, you get one email a day at most. Every email can stop it.",
    });
