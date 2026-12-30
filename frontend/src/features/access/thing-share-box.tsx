import { DoorClosedIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Button } from "@/components/ui/button";
import { ProfileSwitch } from "@/features/public-profile/profile-switch";
import { ShareBox, type ShareBoxProps } from "@/features/sharing/box/share-box";
import { useAllowCopies, useCloseForOthers } from "./mutations";
import { PeopleList } from "./people/people-list";
import { isOpenForPeople, type OwnThing, useThingAccess } from "./queries";

type ThingShareBoxProps = Omit<
    ShareBoxProps,
    "people" | "hasPeople" | "forEverybody"
> & {
    thing: OwnThing;
};

/** The share box of something that the user can also share with people: they come first, then the link. */
export function ThingShareBox({ thing, ...props }: ThingShareBoxProps) {
    const access = useThingAccess(thing);

    if (access.data?.isClosed) {
        return <Closed thing={thing} />;
    }

    const hasPeople = isOpenForPeople(access.data);
    const isShared = hasPeople || props.share?.status === "ACTIVE";

    return (
        <ShareBox
            {...props}
            hasPeople={hasPeople}
            forEverybody={
                <>
                    {access.data && isShared && (
                        <CopySwitch
                            thing={thing}
                            canBeCopied={access.data.canBeCopied}
                        />
                    )}
                    <ProfileSwitch
                        kind={thing.kind}
                        thingId={thing.itemId}
                        share={props.share}
                    />
                </>
            }
            people={
                <PeopleList
                    thing={thing}
                    turnOffLink={
                        props.share?.status === "ACTIVE"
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
