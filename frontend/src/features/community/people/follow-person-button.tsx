import { useState } from "react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { LogInToTakePart } from "@/features/wanted-tap/log-in-to-take-part";
import { rememberTap } from "@/features/wanted-tap/wanted-tap";
import { useFollowPerson } from "../mutations";

type FollowPersonButtonProps = Pick<
    React.ComponentProps<typeof Button>,
    "size" | "className" | "disabled"
> & {
    person: { username: string; name: string };
    isFollowed: boolean;
    /** False for a visitor without a login. The login comes after the tap. */
    isLoggedIn?: boolean;
};

/** The new public collections of this person then come to the page "Discover". */
export function FollowPersonButton({
    person: { username, name },
    isFollowed,
    isLoggedIn = true,
    ...props
}: FollowPersonButtonProps) {
    const follow = useFollowPerson(username);
    const [needsLogin, setNeedsLogin] = useState(false);
    const isOn = follow.isPending ? follow.variables : isFollowed;

    function change() {
        if (!isLoggedIn) {
            rememberTap({ kind: "followPerson", username });
            setNeedsLogin(true);
            return;
        }

        if (!follow.isPending) {
            follow.mutate(!isOn, { onError: showProblem });
        }
    }

    return (
        <>
            <Button
                variant={isOn ? "outline" : "default"}
                aria-pressed={isOn}
                aria-label={isOn ? `Following ${name}` : `Follow ${name}`}
                onClick={change}
                {...props}
            >
                {isOn ? "Following" : "Follow"}
            </Button>
            <LogInToTakePart
                isOpen={needsLogin}
                onClose={() => setNeedsLogin(false)}
                title={`Log in to follow ${name}`}
            />
        </>
    );
}
