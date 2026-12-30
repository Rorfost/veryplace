import { DoorClosedIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ShareBox, type ShareBoxProps } from "@/features/sharing/box/share-box";
import { useCloseForOthers } from "./mutations";
import { PeopleList } from "./people/people-list";
import { isOpenForPeople, type OwnThing, useThingAccess } from "./queries";

type ThingShareBoxProps = Omit<ShareBoxProps, "people" | "hasPeople"> & {
    thing: OwnThing;
};

/** The share box of something that the user can also share with people: they come first, then the link. */
export function ThingShareBox({ thing, ...props }: ThingShareBoxProps) {
    const access = useThingAccess(thing);

    if (access.data?.isClosed) {
        return <Closed thing={thing} />;
    }

    return (
        <ShareBox
            {...props}
            hasPeople={isOpenForPeople(access.data)}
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
