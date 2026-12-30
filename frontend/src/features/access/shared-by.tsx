import { UserTile } from "@/components/user-tile";
import { ReportThingButton } from "@/features/sharing/report/report-thing-button";
import type { ReportedThing } from "@/features/sharing/report/use-report";
import { canEdit, type MyAccess } from "./own-thing";

type SharedByProps = {
    access: MyAccess;
    /** Only for a kind that people can have in their list. Then the user can report it. */
    thing?: ReportedThing;
};

/** Below the name of a thing of somebody else: whose it is, and what the user can do. */
export function SharedBy({ access, thing }: SharedByProps) {
    const { owner } = access;

    if (!owner) {
        return null;
    }

    return (
        <div className="flex items-center gap-2.5 text-muted-foreground">
            <UserTile
                name={owner.name}
                photoUrl={owner.photoUrl}
                className="size-7 rounded-md text-sm"
            />
            <p className="min-w-0 wrap-anywhere">
                Shared by {owner.name}
                {owner.username && ` (@${owner.username})`}.{" "}
                {canEdit(access) ? "You can edit it." : "You can view it."}
            </p>
            {thing && <ReportThingButton thing={thing} />}
        </div>
    );
}
