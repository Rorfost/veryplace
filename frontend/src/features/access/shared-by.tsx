import { UserTile } from "@/components/user-tile";
import { ReportThingButton } from "@/features/sharing/report/report-thing-button";
import type { ReportedThing } from "@/features/sharing/report/use-report";
import { SaveButton } from "@/features/saving/save-button";
import type { SavedCopy } from "@/features/saving/use-save-copy";
import { canEdit, canOnlyAdd, type MyAccess } from "./own-thing";

type SharedByProps = {
    access: MyAccess;
    thing: { kind: SavedCopy["kind"]; itemId: string; name: string };
};

/** Below the name of a thing of somebody else: whose it is, and what the user can do. */
export function SharedBy({ access, thing }: SharedByProps) {
    const { owner } = access;
    const reported = toReported(thing);

    if (!owner) {
        return null;
    }

    return (
        <div className="flex flex-wrap items-center gap-x-3 gap-y-2 text-muted-foreground">
            <div className="flex min-w-0 items-center gap-2.5">
                <UserTile
                    name={owner.name}
                    photoUrl={owner.photoUrl}
                    className="size-7 rounded-md text-sm"
                />
                <p className="min-w-0 wrap-anywhere">
                    Shared by {owner.name}
                    {owner.username && ` (@${owner.username})`}.{" "}
                    {canEdit(access)
                        ? "You can edit it."
                        : canOnlyAdd(access)
                          ? "You can add things."
                          : "You can view it."}
                </p>
                {reported && <ReportThingButton thing={reported} />}
            </div>
            {access.canSaveCopy && (
                <SaveButton
                    look="line"
                    source={{ kind: thing.kind, id: thing.itemId }}
                    name={thing.name}
                />
            )}
        </div>
    );
}

/**
 * Only for a kind that people can have in their list. Everything else belongs to a collection. The
 * name stays out, because an admin never sees it.
 */
function toReported({
    kind,
    itemId,
}: SharedByProps["thing"]): ReportedThing | undefined {
    switch (kind) {
        case "COLLECTION":
        case "NOTE":
        case "FILE":
            return { kind, itemId };
    }
}
