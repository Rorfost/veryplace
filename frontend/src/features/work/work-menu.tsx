import { useState } from "react";
import { CalendarClockIcon, UserPlusIcon } from "lucide-react";
import { MenuItem } from "@/components/ui/menu";
import { GiveDialog } from "./give-dialog";
import { PlaceDialog } from "./place-dialog";
import type { Work } from "./queries";
import { isSecret } from "./work-words";

type ThingInMenu = { placeId: string; name: string; isTask: boolean };

/**
 * Two lines for the menu of a thing, and their windows. The windows stay outside of the menu, because
 * the menu closes after a click.
 */
export function useWorkMenu(
    collectionId: string,
    work: Work | undefined,
    { placeId, name, isTask }: ThingInMenu,
) {
    const [open, setOpen] = useState<"give" | "place">();
    const place = work?.places.find((other) => other.placeId === placeId);
    const close = () => setOpen(undefined);

    if (!work?.canManage || !place) {
        return { items: null, windows: null };
    }

    return {
        items: (
            <>
                {!isSecret(work) && (
                    <MenuItem onClick={() => setOpen("give")}>
                        <UserPlusIcon aria-hidden="true" />
                        Give to somebody
                    </MenuItem>
                )}
                {work.taking !== "OFF" && (
                    <MenuItem onClick={() => setOpen("place")}>
                        <CalendarClockIcon aria-hidden="true" />
                        Places and day
                    </MenuItem>
                )}
            </>
        ),
        windows: (
            <>
                <GiveDialog
                    collectionId={collectionId}
                    people={work.people}
                    placeIds={[placeId]}
                    what={`“${name}”`}
                    isOpen={open === "give"}
                    onClose={close}
                />
                <PlaceDialog
                    collectionId={collectionId}
                    place={place}
                    isTask={isTask}
                    isOpen={open === "place"}
                    onClose={close}
                />
            </>
        ),
    };
}
