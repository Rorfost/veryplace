import { useState } from "react";
import { GlobeIcon, LockIcon, UsersRoundIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { MoreDetails } from "@/components/more-details";
import { SwitchRow } from "@/components/switch-row";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CopyButton } from "@/components/ui/copy-button";
import { FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import type { ApiError } from "@/lib/api-client";
import { withoutScheme } from "@/lib/short-address";
import { ItemNotice } from "../owner/item-notice";
import { QrCodeButton, type QrCodePath } from "../qr-code/qr-code-button";
import { NewShareForm } from "./new-share-form";
import {
    type BoxKind,
    canBeEdited,
    describeAccess,
    isTurnedOn,
    type ShareInBox,
    type ShareActions,
} from "./share";
import { ShareRulesForm } from "./share-rules-form";

export type ShareBoxProps = {
    kind: BoxKind;
    /** Null for something private that has no link yet. */
    share: ShareInBox | null;
    actions: ShareActions;
    /** The address of the picture. Missing only while there is no link. */
    qrCodePath?: QrCodePath;
    /** On a page that has the address of the link as its title. */
    hidesAddress?: boolean;
    /** The list of people, for something that the user can also share with some of them. */
    people?: React.ReactNode;
    /** True when somebody in this list can open it now. */
    hasPeople?: boolean;
    /** True when another link to the same thing works now. */
    hasOtherLink?: boolean;
    /** Below everything else: what counts for the people and for the link. */
    forEverybody?: React.ReactNode;
    /** More about the link, such as how often people opened it. */
    children?: React.ReactNode;
};

/**
 * Who can see something, and the link to it. It is the same for everything that a user shares, on
 * a page or in a window.
 */
export function ShareBox({
    kind,
    share,
    actions,
    people,
    hasPeople = false,
    hasOtherLink = false,
    forEverybody,
    ...linkProps
}: ShareBoxProps) {
    // The button that the user pressed goes away, so the focus moves to what takes its place.
    const [takesFocus, setTakesFocus] = useState(false);

    /** Runs an action, and the next button that appears gets the focus. */
    const withFocus =
        <Input extends unknown[], Result>(
            action: (...input: Input) => Promise<Result>,
        ) =>
        (...input: Input) => {
            setTakesFocus(true);

            return action(...input);
        };

    return (
        <div className="flex max-w-xl flex-col gap-6">
            <WhoCanSee
                kind={kind}
                share={share}
                hasPeople={hasPeople}
                hasOtherLink={hasOtherLink}
            />

            {people && (
                <>
                    <BoxPart title="People">{people}</BoxPart>
                    <h3 className="-mb-2 border-t pt-6 text-lg font-semibold">
                        Link
                    </h3>
                </>
            )}

            {share ? (
                <ShareLink
                    kind={kind}
                    share={share}
                    hasPeople={hasPeople}
                    change={withFocus(actions.change)}
                    remove={actions.remove && withFocus(actions.remove)}
                    takesFocus={takesFocus}
                    {...linkProps}
                />
            ) : (
                actions.create && (
                    <NewShareForm
                        kind={kind}
                        create={withFocus(actions.create)}
                        takesFocus={takesFocus}
                    />
                )
            )}

            {forEverybody && (
                <div className="flex flex-col gap-6 border-t pt-6 empty:hidden *:first:border-t-0 *:first:pt-0">
                    {forEverybody}
                </div>
            )}
        </div>
    );
}

export function BoxPart({
    title,
    children,
}: {
    title: string;
    children: React.ReactNode;
}) {
    return (
        <section aria-label={title} className="border-t pt-6">
            <h3 className="mb-4 text-lg font-semibold">{title}</h3>
            {children}
        </section>
    );
}

/** The first thing in the box, so nobody has to guess it. A screen reader says it again after a change. */
function WhoCanSee({
    kind,
    share,
    hasPeople,
    hasOtherLink,
}: Required<
    Pick<ShareBoxProps, "kind" | "share" | "hasPeople" | "hasOtherLink">
>) {
    const { isShared, who, text } = describeAccess(
        kind,
        share,
        hasPeople,
        hasOtherLink,
    );
    const isOnlyForPeople =
        isShared && !hasOtherLink && !(share && isTurnedOn(share));

    return (
        <div role="status" className="flex items-start gap-3.5">
            <IconBox
                icon={
                    isOnlyForPeople
                        ? UsersRoundIcon
                        : isShared
                          ? GlobeIcon
                          : LockIcon
                }
                tone={isShared ? "strong" : "soft"}
                className="mt-0.5"
            />
            <div className="min-w-0">
                <p className="text-lg font-semibold">{who}</p>
                <p className="text-pretty text-muted-foreground">{text}</p>
            </div>
        </div>
    );
}

type ShareLinkProps = Omit<
    ShareBoxProps,
    "share" | "actions" | "people" | "hasOtherLink"
> &
    Pick<ShareActions, "change" | "remove"> & {
        share: ShareInBox;
        hasPeople: boolean;
        takesFocus: boolean;
    };

function ShareLink({
    kind,
    share,
    hasPeople,
    change,
    remove,
    takesFocus,
    qrCodePath,
    hidesAddress = false,
    children,
}: ShareLinkProps) {
    const counted = kind === "file" ? "download" : "open";
    const isStopped = share.status === "EXPIRED" || share.status === "USED_UP";

    return (
        <>
            <ItemNotice item={share} counted={counted} />

            {!hidesAddress && (
                <p className="font-display text-xl font-bold tracking-tight wrap-anywhere">
                    {withoutScheme(share.url)}
                </p>
            )}

            {share.status !== "BLOCKED" && (
                <>
                    <SwitchButtons
                        share={share}
                        offLabel={hasPeople ? "Turn off link" : "Only me"}
                        change={change}
                        takesFocus={takesFocus}
                    >
                        <CopyButton
                            size="lg"
                            text={share.url}
                            label="Copy link"
                            autoFocus={takesFocus}
                        />
                        {qrCodePath && (
                            <QrCodeButton
                                size="lg"
                                path={qrCodePath}
                                url={share.url}
                            />
                        )}
                    </SwitchButtons>

                    {canBeEdited(kind) && isTurnedOn(share) && (
                        <EditSwitch share={share} change={change} />
                    )}

                    <div className="flex flex-col">
                        {/* It opens by itself when only a new option can help. */}
                        <MoreDetails title="Options" isOpen={isStopped}>
                            <div className="pt-3">
                                <ShareRulesForm
                                    kind={kind}
                                    share={share}
                                    change={change}
                                />
                            </div>
                        </MoreDetails>

                        {children}
                    </div>

                    {remove && (
                        <DeleteLink
                            kind={kind}
                            offLabel={hasPeople ? "Turn off link" : "Only me"}
                            remove={remove}
                        />
                    )}
                </>
            )}
        </>
    );
}

/** Off for every new link. Only somebody with an account can edit, so the owner always knows who it was. */
function EditSwitch({
    share,
    change,
}: Pick<ShareLinkProps, "share" | "change">) {
    const [isTurningOn, setIsTurningOn] = useState<boolean>();

    async function turn(visitorsCanEdit: boolean) {
        setIsTurningOn(visitorsCanEdit);

        try {
            await change({ visitorsCanEdit });
        } catch (error) {
            showProblem(error as ApiError);
        } finally {
            setIsTurningOn(undefined);
        }
    }

    return (
        <SwitchRow
            title="People with the link can edit"
            text="They have to log in first. Then they are in the list of people, and you can remove them."
            isOn={isTurningOn ?? share.visitorsCanEdit ?? false}
            onChange={turn}
        />
    );
}

type SwitchButtonsProps = {
    share: ShareInBox;
    offLabel: string;
    change: ShareActions["change"];
    takesFocus: boolean;
    /** What the user can do with a link that works. */
    children: React.ReactNode;
};

/** Turning it off keeps the link, so the same one works again later, also on a printed card. */
function SwitchButtons({
    share,
    offLabel,
    change,
    takesFocus,
    children,
}: SwitchButtonsProps) {
    const [isWorking, setIsWorking] = useState(false);
    const [problem, setProblem] = useState<string>();

    async function turnOff(turnedOff: boolean) {
        setIsWorking(true);
        setProblem(undefined);

        try {
            await change({ turnedOff });
        } catch (error) {
            setProblem((error as ApiError).message);
        } finally {
            setIsWorking(false);
        }
    }

    const { status } = share;

    // The options below bring it back.
    if (status === "EXPIRED" || status === "USED_UP") {
        return null;
    }

    return (
        <div className="flex flex-col gap-4">
            <FormError>{problem}</FormError>

            {isTurnedOn(share) ? (
                // On a phone, the button that most people need has a line of its own.
                <div className="grid grid-cols-2 gap-3 *:first:col-span-2 sm:flex">
                    {children}
                    <Button
                        variant="outline"
                        size="lg"
                        loading={isWorking}
                        onClick={() => turnOff(true)}
                    >
                        <LockIcon aria-hidden="true" />
                        {offLabel}
                    </Button>
                </div>
            ) : (
                <Button
                    size="lg"
                    loading={isWorking}
                    onClick={() => turnOff(false)}
                    autoFocus={takesFocus}
                    className="self-start"
                >
                    Share again
                </Button>
            )}
        </div>
    );
}

type DeleteLinkProps = {
    kind: BoxKind;
    offLabel: string;
    remove: NonNullable<ShareActions["remove"]>;
};

function DeleteLink({ kind, offLabel, remove }: DeleteLinkProps) {
    return (
        <ConfirmDialog
            trigger={
                <Button variant="outline" className="self-start text-error">
                    Delete link
                </Button>
            }
            title="Delete this link for good?"
            description={`Nobody can open it anymore, and its numbers are gone too. You cannot undo this. To stop it only for some time, choose “${offLabel}”. Your ${kind} stays.`}
            confirmLabel="Delete link"
            destructive
            onConfirm={async () => {
                await remove();
                toast.add({ type: "success", title: "Link deleted" });
            }}
            errorMessage="We could not delete this link. Please try again."
        />
    );
}
