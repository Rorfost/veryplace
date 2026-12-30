"use client";

import { useEffect, useEffectEvent, useRef, useState } from "react";
import { ExternalLinkIcon, LockIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { Message } from "@/components/message";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { Toaster } from "@/components/ui/toast";
import { ReportButton } from "../report/report-button";
import { useSecretKey } from "../secret-lock";
import type { SharedLink } from "../shared-link";
import { ClosedItem, isClosed } from "./closed-item";
import { CollectionVisit } from "./collection/collection-visit";
import { NotOpenYet } from "./not-open-yet";
import { FileFacts } from "./file-facts";
import type { FoundItem } from "./find-shared-item";
import { type OpenedItem, useOpenSharedItem } from "./open-shared-item";
import { OpenedFile } from "./opened-file";
import { OpenedNote } from "./opened-note";
import { MissingKey, OpenedSecret } from "./opened-secret";
import { OpenedText } from "./opened-text";
import { SharePasswordForm } from "./share-password-form";

type ClosedOrOpenItem = Exclude<FoundItem, { problem: unknown }>;

const LIMITED_OPENS = "It opens only a limited number of times.";
const NO_LIMIT = "Use the button to open it.";
const TRUST_THE_SENDER =
    "It comes from another person, not from VeryPlace. Download it only if you trust the person who sent you the link.";
const ONE_FOR_EACH_CLICK = "Each click on the button uses one of them.";

/** The words of each kind. "limit" is for an item that opens only some times. */
const kinds = {
    LINK: {
        name: "link",
        icon: itemIcons.link,
        button: "Open link",
        ready: "This link is ready to open",
        limit: LIMITED_OPENS,
        whatAClickDoes: ONE_FOR_EACH_CLICK,
        withoutLimit: NO_LIMIT,
    },
    TEXT: {
        name: "text",
        icon: itemIcons.text,
        button: "Open text",
        ready: "This text is ready to open",
        limit: LIMITED_OPENS,
        whatAClickDoes: ONE_FOR_EACH_CLICK,
        withoutLimit: NO_LIMIT,
    },
    NOTE: {
        name: "note",
        icon: itemIcons.note,
        button: "Open note",
        ready: "This note is ready to open",
        limit: LIMITED_OPENS,
        whatAClickDoes: ONE_FOR_EACH_CLICK,
        withoutLimit: NO_LIMIT,
    },
    SECRET: {
        name: "secret",
        icon: itemIcons.secret,
        button: "Open secret",
        ready: "This secret is ready to open",
        limit: "It opens only one time and is then gone.",
        whatAClickDoes: "Open it when you are ready to save it.",
        withoutLimit: NO_LIMIT,
    },
    FILE: {
        name: "file",
        icon: itemIcons.file,
        button: "Download file",
        ready: "This file is ready to download",
        limit: "People can download it only a limited number of times.",
        whatAClickDoes: ONE_FOR_EACH_CLICK,
        withoutLimit: TRUST_THE_SENDER,
    },
    COLLECTION: {
        name: "collection",
        icon: itemIcons.collection,
        button: "Open collection",
        ready: "This collection is ready to open",
        limit: LIMITED_OPENS,
        whatAClickDoes: ONE_FOR_EACH_CLICK,
        withoutLimit: NO_LIMIT,
    },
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

    if ("problem" in item) {
        return <ClosedItem problem={item.problem} />;
    }

    if (item.opensAt) {
        return <NotOpenYet opensAt={item.opensAt} />;
    }

    if (opening.error && isClosed(opening.error.code)) {
        return <ClosedItem problem={opening.error.code} takesFocus />;
    }

    return (
        <>
            {/* It takes all free space, so the button is always at the bottom of the page. */}
            <div className="flex w-full flex-1 flex-col items-center">
                {item.kind === "COLLECTION" ? (
                    <CollectionVisit
                        link={link}
                        collects={item.collects}
                        onOpenAgain={opening.reset}
                    >
                        <ReadyItem item={item} opening={opening} />
                    </CollectionVisit>
                ) : (
                    <WorkingItem item={item} opening={opening} />
                )}
            </div>
            <ReportButton />
            <Toaster />
        </>
    );
}

type WorkingItemProps = {
    item: ClosedOrOpenItem;
    opening: ReturnType<typeof useOpenSharedItem>;
};

/** Before and after it opens. */
function WorkingItem({ item, opening }: WorkingItemProps) {
    const secretKey = useSecretKey();

    if (opening.isSuccess) {
        return <Opened {...opening.data} />;
    }

    if (item.kind === "SECRET" && secretKey === null) {
        // Opening it now would delete a secret that this visitor cannot read.
        return <MissingKey />;
    }

    return <ReadyItem item={item} opening={opening} />;
}

function ReadyItem({ item, opening }: WorkingItemProps) {
    // Without a password and a limit, there is nothing to ask the visitor. The proxy already does
    // this for links, so here it is always an item with a page of ours. Only a file never starts to
    // download by itself.
    const [opensByItself, setOpensByItself] = useState(
        !item.needsPassword &&
            !item.hasOpenLimit &&
            !item.website &&
            item.kind !== "FILE",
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

    const { name, icon, button, ready, limit, whatAClickDoes, withoutLimit } =
        kinds[item.kind];

    function textBeforeOpening() {
        if (item.website) {
            return "Someone without an account made it. Open it only if you know this website, or trust the person who sent the link.";
        }

        if (!item.hasOpenLimit) {
            return withoutLimit;
        }

        const aboutTheLimit = `${limit} ${whatAClickDoes}`;

        return item.kind === "FILE"
            ? `${TRUST_THE_SENDER} ${aboutTheLimit}`
            : aboutTheLimit;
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
                    buttonText={button}
                    isPending={opening.isPending}
                    open={opening.mutate}
                />
            </Message>
        );
    }

    return (
        <Message
            icon={icon}
            title={item.website ? `This link goes to ${item.website}` : ready}
            text={textBeforeOpening()}
        >
            {item.file && <FileFacts {...item.file} />}

            {opening.error && (
                <Alert variant="error" className="w-full">
                    {opening.error.message}
                </Alert>
            )}

            <Button size="lg" loading={opening.isPending} onClick={open}>
                {button}
            </Button>
        </Message>
    );
}

/** Only the field of its kind has a value. */
function Opened({
    targetUrl,
    text,
    note,
    editKey,
    saveKey,
    encryptedText,
    file,
}: OpenedItem) {
    if (text) {
        return <OpenedText text={text} />;
    }

    if (note) {
        return <OpenedNote note={note} editKey={editKey} saveKey={saveKey} />;
    }

    if (encryptedText) {
        return <OpenedSecret encryptedText={encryptedText} />;
    }

    if (file) {
        return <OpenedFile file={file} saveKey={saveKey} />;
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
