import { cn } from "cn";

/**
 * The picture of a switch, for a menu item or a button that turns something on and off. It has the
 * color of the text around it. The item itself must tell screen readers if it is on.
 */
export function SwitchMark({ isOn }: { isOn: boolean }) {
    return (
        <span
            aria-hidden="true"
            className={cn(
                "flex h-6 w-10 shrink-0 items-center rounded-full border-2 border-current p-0.75 transition-colors duration-200 motion-reduce:transition-none",
                isOn && "bg-current",
            )}
        >
            <span
                className={cn(
                    "size-3.5 rounded-full bg-current transition-[translate,background-color] duration-200 ease-settle motion-reduce:transition-none",
                    isOn && "translate-x-4 bg-(--block,var(--vp-overlay))",
                )}
            />
        </span>
    );
}
