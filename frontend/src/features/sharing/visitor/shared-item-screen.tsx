"use client";

import { useEffect, useEffectEvent, useRef, useState } from "react";
import { ExternalLinkIcon, LockIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { Message } from "@/components/message";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useSecretKey } from "../secret-lock";
import type { SharedLink } from "../shared-link";
import { ClosedItem, isClosed } from "./closed-item";
import type { FoundItem } from "./find-shared-item";
import { type OpenedItem, useOpenSharedItem } from "./open-shared-item";
import { MissingKey, OpenedSecret } from "./opened-secret";
import { OpenedText } from "./opened-text";
import { SharePasswordForm } from "./share-password-form";

type ClosedOrOpenItem = Exclude<FoundItem, { problem: unknown }>;

const kinds = {
    LINK: { name: "link", icon: itemIcons.link },
    TEXT: { name: "text", icon: itemIcons.text },
    SECRET: { name: "secret", icon: itemIcons.secret },
} satisfies Record<ClosedOrOpenItem["kind"], unknown>;

type SharedItemScreenProps = {
    link: SharedLink;
    item: FoundItem;
};

/**
 * What a visitor sees at a public link. Before the item opens, it never shows the content or where a
 * link goes, because this is what the password or the limit protects. Only a link of somebody without
 * an account says where it goes, so the visitor can decide.
 */
export function SharedItemScreen({ link, item }: SharedItemScreenProps) {
    const opening = useOpenSharedItem(link);
    const secretKey = useSecretKey();

    if ("problem" in item) {
        return <ClosedItem problem={item.problem} />;
    }

    if (opening.isSuccess) {
        return <Opened {...opening.data} />;
    }

    if (opening.error && isClosed(opening.error.code)) {
        return <ClosedItem problem={opening.error.code} takesFocus />;
    }

    if (item.kind === "SECRET" && secretKey === null) {
        // Opening it now would delete a secret that this visitor cannot read.
        return <MissingKey />;
    }

    return <ReadyItem item={item} opening={opening} />;
}

type ReadyItemProps = {
    item: ClosedOrOpenItem;
    opening: ReturnType<typeof useOpenSharedItem>;
};

function ReadyItem({ item, opening }: ReadyItemProps) {
    // Without a password and a limit, there is nothing to ask the visitor. The proxy already does
    // this for links, so here it is always an item with a page of ours.
    const [opensByItself, setOpensByItself] = useState(
        !item.needsPassword && !item.hasOpenLimit && !item.website,
    );
    const hasStarted = useRef(false);

    // The owner can add a password while this page is open.
    const [hasNewPassword, setHasNewPassword] = useState(false);

    function open() {
        opening.mutate(
            {},
            {
                onError: ({ code }) => {
                    setOpensByItself(false);
                    setHasNewPassword(code === "SHARE_PASSWORD_NEEDED");
                },
            },
        );
    }

    const start = useEffectEvent(() => {
        // While we develop, React runs every effect two times, but this must count only one open.
        if (opensByItself && !hasStarted.current) {
            hasStarted.current = true;
            open();
        }
    });

    useEffect(() => start(), []);

    const { name, icon } = kinds[item.kind];
    const buttonText = `Open ${name}`;
    const isSecret = item.kind === "SECRET";
    const limit = isSecret
        ? "It opens only one time and is then gone."
        : "It opens only a limited number of times.";
    const whatAClickDoes = isSecret
        ? "Open it when you are ready to save it."
        : "Each click on the button uses one of them.";

    function textBeforeOpening() {
        if (item.website) {
            return "Someone without an account made it. Open it only if you know this website, or trust the person who sent the link.";
        }

        return item.hasOpenLimit
            ? `${limit} ${whatAClickDoes}`
            : "Use the button to open it.";
    }

    if (opensByItself) {
        return <LoadingIndicator>Opening the {name}…</LoadingIndicator>;
    }

    if (item.needsPassword || hasNewPassword) {
        const askForPassword =
            "Ask the person who sent it if you do not have one.";

        return (
            <Message
                icon={LockIcon}
                title={`This ${name} needs a password`}
                text={
                    item.hasOpenLimit
                        ? `${askForPassword} ${limit}`
                        : askForPassword
                }
                takesFocus={hasNewPassword}
            >
                <SharePasswordForm
                    buttonText={buttonText}
                    isPending={opening.isPending}
                    open={opening.mutate}
                />
            </Message>
        );
    }

    return (
        <Message
            icon={icon}
            title={
                item.website
                    ? `This link goes to ${item.website}`
                    : `This ${name} is ready to open`
            }
            text={textBeforeOpening()}
        >
            {opening.error && (
                <Alert variant="error" className="w-full">
                    {opening.error.message}
                </Alert>
            )}

            <Button size="lg" loading={opening.isPending} onClick={open}>
                {buttonText}
            </Button>
        </Message>
    );
}

/** Only the field of its kind has a value. */
function Opened({ targetUrl, text, encryptedText }: OpenedItem) {
    if (text) {
        return <OpenedText text={text} />;
    }

    if (encryptedText) {
        return <OpenedSecret encryptedText={encryptedText} />;
    }

    return targetUrl && <OpenedLink targetUrl={targetUrl} />;
}

/** Most visitors see it only for a moment. It stays when the browser saves a file from the website. */
function OpenedLink({ targetUrl }: { targetUrl: string }) {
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
