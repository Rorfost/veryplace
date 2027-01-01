import { useQueryClient } from "@tanstack/react-query";
import { DoorClosedIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Button } from "@/components/ui/button";
import { ProfileSwitch } from "@/features/public-profile/profile-switch";
import { ShareBox, type ShareBoxProps } from "@/features/sharing/box/share-box";
import { isTurnedOn } from "@/features/sharing/box/share";
import { useAllowCopies, useCloseForOthers } from "./mutations";
import { MoreLinks } from "./links/more-links";
import { reloadLinks, useHasOpenLink } from "./links/queries";
import { PeopleList } from "./people/people-list";
import { isOpenForPeople, type OwnThing, useThingAccess } from "./queries";

type ThingShareBoxProps = Omit<
    ShareBoxProps,
    "people" | "hasPeople" | "forEverybody"
> & {
    thing: OwnThing;
    /** One more way to share, such as a link that collects things. */
    more?: React.ReactNode;
    /** True when it is on the public profile by itself, so there is nothing to choose. */
    isAlwaysOnProfile?: boolean;
};

/** The share box of something that the user can also share with people: they come first, then the link. */
export function ThingShareBox({
    thing,
    more,
    isAlwaysOnProfile = false,
    ...props
}: ThingShareBoxProps) {
    const queryClient = useQueryClient();
    const access = useThingAccess(thing);
    const hasLink = useHasOpenLink(thing, props.share);

    if (access.data?.isClosed) {
        return <Closed thing={thing} />;
    }

    const hasPeople = isOpenForPeople(access.data);
    const isShared = hasPeople || hasLink;
    const { create, change, remove } = props.actions;

    /** Another link can take the place of the one that is gone, and the list of links changes. */
    async function withReload<Result>(action: Promise<Result>) {
        const result = await action;
        await reloadLinks(queryClient, thing);

        return result;
    }

    return (
        <ShareBox
            {...props}
            actions={{
                change,
                create: create && ((rules) => withReload(create(rules))),
                remove: remove && (() => withReload(remove())),
            }}
            hasPeople={hasPeople}
            hasOtherLink={hasLink && props.share?.status !== "ACTIVE"}
            forEverybody={
                <>
                    {props.share && (
                        <MoreLinks thing={thing} kind={props.kind} />
                    )}
                    {access.data && isShared && (
                        <CopySwitch
                            thing={thing}
                            canBeCopied={access.data.canBeCopied}
                        />
                    )}
                    {!isAlwaysOnProfile && (
                        <ProfileSwitch
                            kind={thing.kind}
                            thingId={thing.itemId}
                            share={props.share}
                        />
                    )}
                    {more}
                </>
            }
            people={
                <PeopleList
                    thing={thing}
                    turnOffLink={
                        props.share && isTurnedOn(props.share)
                            ? () => props.actions.change({ turnedOff: true })
                            : undefined
                    }
                />
            }
        />
    );
}

type CopySwitchProps = { thing: OwnThing; canBeCopied: boolean };

/** On for everything new. It says honestly what it cannot stop. */
function CopySwitch({ thing, canBeCopied }: CopySwitchProps) {
    const allow = useAllowCopies(thing);

    return (
        <SwitchRow
            title="People can save a copy"
            text="They get a button that saves it to their own VeryPlace. Without the button, they can still copy a text by hand or keep a file that they downloaded."
            isOn={allow.isPending ? allow.variables : canBeCopied}
            onChange={(isOn) => allow.mutate(isOn, { onError: showProblem })}
        />
    );
}

/** Its people and its link are still saved, so one click brings everything back. */
function Closed({ thing }: { thing: OwnThing }) {
    const close = useCloseForOthers();

    return (
        <div className="flex max-w-xl flex-col items-start gap-5">
            <div role="status" className="flex items-start gap-3.5">
                <IconBox icon={DoorClosedIcon} className="mt-0.5" />
                <div className="min-w-0">
                    <p className="text-lg font-semibold">Closed for others</p>
                    <p className="text-pretty text-muted-foreground">
                        Only you can open this now. Its people and its link are
                        saved for later.
                    </p>
                </div>
            </div>

            <Button
                size="lg"
                loading={close.isPending}
                onClick={() =>
                    close.mutate(
                        { ...thing, isClosed: false },
                        { onError: showProblem },
                    )
                }
            >
                Open again
            </Button>
        </div>
    );
}
