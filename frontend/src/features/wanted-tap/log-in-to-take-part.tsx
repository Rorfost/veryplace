import { ButtonLink } from "@/components/ui/button-link";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { loginAddress } from "@/features/account/next-page";

type LogInToTakePartProps = {
    isOpen: boolean;
    onClose: () => void;
    /** Why it needs a login. */
    title: string;
};

/** After a tap without a login. The browser already remembers the tap. */
export function LogInToTakePart({
    isOpen,
    onClose,
    title,
}: LogInToTakePartProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>{title}</DialogTitle>
                    <DialogDescription>
                        This browser remembers your tap for one hour. After the
                        login it counts by itself, and you are back here.
                    </DialogDescription>
                </DialogHeader>
                <DialogFooter>
                    <ButtonLink
                        href={
                            isOpen
                                ? loginAddress(window.location.pathname)
                                : "/login"
                        }
                        variant="outline"
                    >
                        Log in
                    </ButtonLink>
                    <ButtonLink href="/signup">Create account</ButtonLink>
                </DialogFooter>
            </DialogContent>
        </Dialog>
    );
}
