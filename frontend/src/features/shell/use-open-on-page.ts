import { useState } from "react";
import { usePathname } from "next/navigation";

/** For a menu that closes when another page opens, for example when the user goes back in the browser. */
export function useOpenOnPage() {
    const pathname = usePathname();
    const [openOn, setOpenOn] = useState<string>();

    if (openOn && openOn !== pathname) {
        setOpenOn(undefined);
    }

    return {
        isOpen: openOn === pathname,
        setIsOpen: (isOpen: boolean) =>
            setOpenOn(isOpen ? pathname : undefined),
    };
}
