import { ShareIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { copyText } from "@/lib/copy-text";

/** A phone opens its own window for sharing. Everybody else gets the address in the clipboard. */
export function ShareProfileButton({ name }: { name: string }) {
    async function share() {
        const url = window.location.origin + window.location.pathname;
        const isPhone = window.matchMedia("(pointer: coarse)").matches;

        if (isPhone && navigator.share) {
            // Somebody who closes the window did nothing wrong.
            await navigator.share({ title: name, url }).catch(() => {});
            return;
        }

        await copyText(url);
    }

    return (
        <Button variant="outline" onClick={share}>
            <ShareIcon aria-hidden="true" />
            Share
        </Button>
    );
}
