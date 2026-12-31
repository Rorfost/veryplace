import { useState } from "react";
import {
    EllipsisIcon,
    LinkIcon,
    LockIcon,
    LockOpenIcon,
    PencilIcon,
    PlusIcon,
} from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CopyButton } from "@/components/ui/copy-button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { OpensDetails } from "@/features/sharing/analytics/opens-section";
import type { BoxKind } from "@/features/sharing/box/share";
import { describeOpens } from "@/features/sharing/owner/item-state";
import { QrCodeButton } from "@/features/sharing/qr-code/qr-code-button";
import { withIds } from "@/lib/api-path";
import { withoutScheme } from "@/lib/short-address";
import type { OwnThing } from "../queries";
import { LinkForm } from "./link-form";
import {
    type ThingLink,
    thingLinksKey,
    useLinkChanges,
    useThingLinks,
} from "./queries";

type MoreLinksProps = { thing: OwnThing; kind: BoxKind };

/** One link for the family and another one for the friends. Most people never need it, so it is small. */
export function MoreLinks({ thing, kind }: MoreLinksProps) {
    const { data } = useThingLinks(thing, true);
    const { turnOffAll } = useLinkChanges(thing);
    const [isAdding, setIsAdding] = useState(false);

    if (!data) {
        return null;
    }

    const others = data.links.filter(({ role }) => role === "EXTRA");
    const isOneOpen = data.links.some(({ share }) => share.status === "ACTIVE");

    return (
        <section aria-label="More links">
            {others.length > 0 && (
                <>
                    <h3 className="mb-1 text-lg font-semibold">More links</h3>
                    <ul>
                        {others.map((link) => (
                            <LinkRow
                                key={link.id}
                                thing={thing}
                                kind={kind}
                                link={link}
                            />
                        ))}
                    </ul>
                </>
            )}

            <div className="flex flex-wrap items-center gap-x-2">
                <Button
                    variant="ghost"
                    size="sm"
                    disabled={data.links.length >= data.maxLinks}
                    onClick={() => setIsAdding(true)}
                    className="-ml-3"
                >
                    <PlusIcon aria-hidden="true" />
                    New link
                </Button>
                {data.links.length > 1 && isOneOpen && (
                    <ConfirmDialog
                        trigger={
                            <Button variant="ghost" size="sm">
                                Turn off all links
                            </Button>
                        }
                        title="Turn off all links?"
                        description={`Nobody can open this ${kind} with a link anymore. People in the list keep their access. You can turn on each link again.`}
                        confirmLabel="Turn off all"
                        onConfirm={() => turnOffAll.mutateAsync()}
                        errorMessage="We could not turn off the links. Please try again."
                    />
                )}
            </div>
            {data.links.length >= data.maxLinks && (
                <p className="text-sm text-muted-foreground">
                    One {kind} can have {data.maxLinks} links.
                </p>
            )}

            <Dialog open={isAdding} onOpenChange={setIsAdding}>
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle>New link</DialogTitle>
                        <DialogDescription>
                            It has its own rules and its own numbers, and you
                            can turn it off alone.
                        </DialogDescription>
                    </DialogHeader>
                    <LinkForm
                        thing={thing}
                        kind={kind}
                        onSaved={() => {
                            setIsAdding(false);
                            toast.add({
                                type: "success",
                                title: "Your new link is ready",
                            });
                        }}
                    />
                </DialogContent>
            </Dialog>
        </section>
    );
}

const states: Record<ThingLink["share"]["status"], string | null> = {
    ACTIVE: null,
    NOT_OPEN_YET: "Not open yet",
    TURNED_OFF: "Turned off",
    EXPIRED: "Expired",
    USED_UP: "Used up",
    BLOCKED: "Blocked by VeryPlace",
};

type LinkRowProps = MoreLinksProps & { link: ThingLink };

function LinkRow({ thing, kind, link }: LinkRowProps) {
    const { id: linkId, share } = link;
    const { change, remove } = useLinkChanges(thing);
    const [isOpen, setIsOpen] = useState(false);
    const counted = kind === "file" ? "download" : "open";
    const address = withoutScheme(share.url);
    const name = link.label ?? address;
    const isActive = share.status === "ACTIVE";
    const canTurn = isActive || share.status === "TURNED_OFF";

    const ids = { ...thing, linkId };

    return (
        <li className="flex min-h-14 items-center gap-2 py-2">
            <div className="min-w-0 flex-1 leading-snug">
                <p dir="auto" className="truncate font-medium">
                    {name}
                </p>
                <p className="truncate text-sm text-muted-foreground">
                    {[
                        states[share.status],
                        link.label && address,
                        describeOpens(share, counted),
                    ]
                        .filter(Boolean)
                        .join(", ")}
                </p>
            </div>

            {isActive && (
                <CopyButton
                    variant="ghost"
                    hasOnlyIcon
                    text={share.url}
                    label={`Copy the link: ${name}`}
                />
            )}

            {share.status !== "BLOCKED" && (
                <Menu>
                    <MenuTrigger
                        aria-label={`More for ${name}`}
                        render={
                            <Button
                                variant="ghost"
                                size="icon"
                                className="-mr-2 text-muted-foreground"
                            />
                        }
                    >
                        <EllipsisIcon aria-hidden="true" />
                    </MenuTrigger>
                    <MenuContent align="end">
                        <MenuItem onClick={() => setIsOpen(true)}>
                            <PencilIcon aria-hidden="true" />
                            Rules and numbers
                        </MenuItem>
                        {canTurn && (
                            <MenuItem
                                onClick={() =>
                                    change.mutate(
                                        {
                                            linkId,
                                            changes: { turnedOff: isActive },
                                        },
                                        { onError: showProblem },
                                    )
                                }
                            >
                                {isActive ? (
                                    <LockIcon aria-hidden="true" />
                                ) : (
                                    <LockOpenIcon aria-hidden="true" />
                                )}
                                {isActive ? "Turn off" : "Turn on"}
                            </MenuItem>
                        )}
                    </MenuContent>
                </Menu>
            )}

            <Dialog open={isOpen} onOpenChange={setIsOpen}>
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle className="wrap-anywhere">
                            {name}
                        </DialogTitle>
                        <DialogDescription className="flex items-center gap-2 wrap-anywhere">
                            <LinkIcon
                                aria-hidden="true"
                                className="size-4 shrink-0"
                            />
                            {address}
                        </DialogDescription>
                    </DialogHeader>
                    <div className="flex flex-wrap gap-3">
                        <CopyButton text={share.url} label="Copy link" />
                        <QrCodeButton
                            path={withIds(
                                "/thing-links/{kind}/{itemId}/{linkId}/qr-code",
                                ids,
                            )}
                            url={share.url}
                        />
                    </div>
                    <OpensDetails
                        kind={kind}
                        counted={counted}
                        item={share}
                        itemKey={[...thingLinksKey(thing), linkId]}
                        path={withIds(
                            "/thing-links/{kind}/{itemId}/{linkId}/analytics",
                            ids,
                        )}
                    />
                    <LinkForm
                        thing={thing}
                        kind={kind}
                        link={link}
                        onSaved={() => {
                            setIsOpen(false);
                            toast.add({ type: "success", title: "Link saved" });
                        }}
                    />
                    <ConfirmDialog
                        trigger={
                            <Button
                                variant="outline"
                                className="self-start text-error"
                            >
                                Delete link
                            </Button>
                        }
                        title="Delete this link for good?"
                        description={`Nobody can open it anymore, and its numbers are gone too. Your ${kind} and its other links stay.`}
                        confirmLabel="Delete link"
                        destructive
                        onConfirm={() => remove.mutateAsync(linkId)}
                        errorMessage="We could not delete this link. Please try again."
                    />
                </DialogContent>
            </Dialog>
        </li>
    );
}
