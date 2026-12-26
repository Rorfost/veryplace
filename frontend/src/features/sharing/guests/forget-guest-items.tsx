import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { forgetGuestItems, type GuestItem } from "./guest-items";

/** For a shared computer. It removes only the list, because the links may still be in use. */
export function ForgetGuestItems({ items }: { items: GuestItem[] }) {
    return (
        <ConfirmDialog
            trigger={<Button variant="outline">Forget them here</Button>}
            title="Forget them in this browser?"
            description="Their links still work until their last day. But after this, nobody can delete them or keep them in an account."
            confirmLabel="Forget them"
            destructive
            onConfirm={() => forgetGuestItems(items.map(({ id }) => id))}
        />
    );
}
