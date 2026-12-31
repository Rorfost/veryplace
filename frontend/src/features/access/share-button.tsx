import { cn } from "cn";
import { GlobeIcon, Share2Icon, UsersRoundIcon } from "lucide-react";
import { Button } from "@/components/ui/button";

type ShareButtonProps = {
    isShared: boolean;
    /** Without a link, only the people in the list can open it. */
    hasLink: boolean;
    onClick: () => void;
    /** Smaller and quiet, next to the other buttons above a text. */
    isInToolbar?: boolean;
};

/** Opens the share box. It always says if other people can open the thing. */
export function ShareButton({
    isShared,
    hasLink,
    onClick,
    isInToolbar = false,
}: ShareButtonProps) {
    const Icon = hasLink ? GlobeIcon : isShared ? UsersRoundIcon : Share2Icon;
    const quiet = isInToolbar ? "ghost" : "default";

    return (
        <Button
            variant={isShared ? "secondary" : quiet}
            size={isInToolbar ? "sm" : "default"}
            aria-haspopup="dialog"
            onClick={onClick}
            className={cn(isInToolbar && "mr-1")}
        >
            <Icon aria-hidden="true" />
            {isShared ? "Shared" : "Share"}
        </Button>
    );
}
