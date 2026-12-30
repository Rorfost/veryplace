import { UserTile } from "@/components/user-tile";
import { canEdit, type MyAccess } from "./own-thing";

/** Below the name of a thing of somebody else: whose it is, and what the user can do. */
export function SharedBy({ access }: { access: MyAccess }) {
    const { owner } = access;

    if (!owner) {
        return null;
    }

    return (
        <p className="flex items-center gap-2.5 text-muted-foreground">
            <UserTile
                name={owner.name}
                photoUrl={owner.photoUrl}
                className="size-7 rounded-md text-sm"
            />
            <span className="min-w-0 wrap-anywhere">
                Shared by {owner.name}
                {owner.username && ` (@${owner.username})`}.{" "}
                {canEdit(access) ? "You can edit it." : "You can view it."}
            </span>
        </p>
    );
}
