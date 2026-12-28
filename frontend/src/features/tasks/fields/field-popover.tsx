import { useState } from "react";
import {
    Popover,
    PopoverContent,
    PopoverTrigger,
} from "@/components/ui/popover";

type FieldPopoverProps = {
    /** The button that opens it. */
    trigger: React.ReactElement;
    label: string;
    children: (close: () => void) => React.ReactNode;
};

/** The window for one field of a task. It always opens with the saved values. */
export function FieldPopover({ trigger, label, children }: FieldPopoverProps) {
    const [isOpen, setIsOpen] = useState(false);
    const [visit, setVisit] = useState(0);

    function changeOpen(open: boolean) {
        setIsOpen(open);

        // The old inputs may still be there while the window closes.
        if (open) {
            setVisit(visit + 1);
        }
    }

    return (
        <Popover open={isOpen} onOpenChange={changeOpen}>
            <PopoverTrigger render={trigger} />

            <PopoverContent key={visit} aria-label={label}>
                {children(() => setIsOpen(false))}
            </PopoverContent>
        </Popover>
    );
}
