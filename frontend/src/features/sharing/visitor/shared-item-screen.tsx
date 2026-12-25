"use client";

import { useState } from "react";
import { ExternalLinkIcon, LinkIcon, LockIcon } from "lucide-react";
import { Message } from "@/components/message";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import type { SharedLink } from "../shared-link";
import { ClosedItem, isClosed } from "./closed-item";
import type { FoundItem } from "./find-shared-item";
import { useOpenSharedItem } from "./open-shared-item";
import { SharePasswordForm } from "./share-password-form";

type SharedItemScreenProps = {
    link: SharedLink;
    item: FoundItem;
};

/**
 * What a visitor sees before a link opens. It never shows where the link goes, because this is the
 * content that the password or the limit protects.
 */
export function SharedItemScreen({ link, item }: SharedItemScreenProps) {
    const opening = useOpenSharedItem(link);

    if ("problem" in item) {
        return <ClosedItem problem={item.problem} />;
    }

    if (opening.isSuccess) {
        return <Opened targetUrl={opening.data.targetUrl} />;
    }

    if (opening.error && isClosed(opening.error.code)) {
        return <ClosedItem problem={opening.error.code} takesFocus />;
    }

    return <ReadyItem item={item} opening={opening} />;
}

type ReadyItemProps = {
    item: Exclude<FoundItem, { problem: unknown }>;
    opening: ReturnType<typeof useOpenSharedItem>;
};

function ReadyItem({ item, opening }: ReadyItemProps) {
    // The owner can add a password while this page is open.
    const [hasNewPassword, setHasNewPassword] = useState(false);
    const limit = "It opens only a limited number of times.";
    const askForPassword = "Ask the person who sent it if you do not have one.";

    if (item.needsPassword || hasNewPassword) {
        return (
            <Message
                icon={LockIcon}
                title="This link needs a password"
                text={
                    item.hasOpenLimit
                        ? `${askForPassword} ${limit}`
                        : askForPassword
                }
                takesFocus={hasNewPassword}
            >
                <SharePasswordForm
                    isPending={opening.isPending}
                    open={opening.mutate}
                />
            </Message>
        );
    }

    function open() {
        opening.mutate(
            {},
            {
                onError: ({ code }) =>
                    setHasNewPassword(code === "SHARE_PASSWORD_NEEDED"),
            },
        );
    }

    return (
        <Message
            icon={LinkIcon}
            title="This link is ready to open"
            text={`${limit} Each click on the button uses one of them.`}
        >
            {opening.error && (
                <Alert variant="error" className="w-full">
                    {opening.error.message}
                </Alert>
            )}

            <Button size="lg" loading={opening.isPending} onClick={open}>
                Open link
            </Button>
        </Message>
    );
}

/** Most visitors see it only for a moment. It stays when the browser saves a file from the website. */
function Opened({ targetUrl }: { targetUrl: string }) {
    return (
        <Message
            icon={ExternalLinkIcon}
            title="The website opens now"
            text="If nothing happens, use the button."
            takesFocus
        >
            <ButtonLink href={targetUrl} size="lg">
                Open website
            </ButtonLink>
        </Message>
    );
}
