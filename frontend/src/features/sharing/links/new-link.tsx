import { useState } from "react";
import { Button } from "@/components/ui/button";
import { withoutScheme } from "@/lib/short-address";
import { ReadyLink } from "../owner/ready-link";
import { CreateLinkForm } from "./create-link-form";
import { LinkQrCode } from "./link-qr-code";
import type { Link } from "./queries";

/** Makes a short link, and then shows it in the same place. */
export function NewLink({
    username,
    onCreated,
}: {
    username?: string;
    onCreated?: (link: Link) => void;
}) {
    const [created, setCreated] = useState<Link | null>(null);
    const [madeOne, setMadeOne] = useState(false);

    if (!created) {
        return (
            <CreateLinkForm
                username={username}
                // The button "Create another" is gone, so the focus needs a new place.
                autoFocus={madeOne}
                onCreated={(link) => {
                    setCreated(link);
                    setMadeOne(true);
                    onCreated?.(link);
                }}
            />
        );
    }

    return (
        <ReadyLink
            title="Your short link is ready"
            url={created.shortUrl}
            text={
                <>
                    It opens{" "}
                    <span className="wrap-anywhere">
                        {withoutScheme(created.targetUrl)}
                    </span>
                </>
            }
        >
            <LinkQrCode link={created} />
            <Button variant="outline" onClick={() => setCreated(null)}>
                Create another
            </Button>
        </ReadyLink>
    );
}
