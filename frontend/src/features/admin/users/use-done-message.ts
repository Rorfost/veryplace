import { useRef } from "react";
import { toast } from "@/components/ui/toast";

/** After an action, its button is often gone. So the heading of the section gets the focus. */
export function useDoneMessage() {
    const heading = useRef<HTMLHeadingElement>(null);

    function showDone(title: string, description?: string) {
        toast.add({ type: "success", title, description });
        heading.current?.focus();
    }

    return { heading, showDone };
}
