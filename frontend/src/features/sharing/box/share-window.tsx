import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";

type ShareWindowProps = {
    /** What the user shares, such as the title of a note. */
    name: string;
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
    /** The "ShareBox". */
    children: React.ReactNode;
};

/** The share box above the page, for something that has no page of its own. */
export function ShareWindow({
    name,
    isOpen,
    onOpenChange,
    children,
}: ShareWindowProps) {
    return (
        <Dialog open={isOpen} onOpenChange={onOpenChange}>
            <DialogContent className="max-w-xl">
                <DialogHeader>
                    <DialogTitle className="line-clamp-2 wrap-anywhere">
                        Share “{name}”
                    </DialogTitle>
                </DialogHeader>

                {children}
            </DialogContent>
        </Dialog>
    );
}
