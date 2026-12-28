"use client";

import { Toast as ToastPrimitive } from "@base-ui/react/toast";
import { cn } from "cn";
import { XIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Spinner } from "@/components/ui/spinner";
import { type Status, StatusIcon } from "@/components/ui/status-icon";

const SHOW_FOR_MS = 6000;

/**
 * Shows a short message that goes away by itself, from anywhere in the app:
 *
 *     toast.add({ type: "success", title: "Note saved" });
 *
 * Use an Alert in the page for a problem that the user has to fix.
 */
const toast = ToastPrimitive.createToastManager();

function isStatus(type: string | undefined): type is Status {
    return (
        type === "info" ||
        type === "success" ||
        type === "warning" ||
        type === "error"
    );
}

function ToastIcon({ type }: { type: string | undefined }) {
    if (type === "loading") {
        return <Spinner className="mt-0.5 text-link" />;
    }

    return isStatus(type) ? (
        <StatusIcon status={type} className="mt-0.5" />
    ) : null;
}

/*
 * Base UI measures the messages and gives the numbers as CSS variables. The newest message is in
 * front and the older ones look out behind it. They open into a list when the user points at them.
 */
const toastLayout = [
    "[--gap:0.75rem] [--peek:0.75rem] [--scale:calc(max(0,1-(var(--toast-index)*0.06)))] [--shrink:calc(1-var(--scale))]",
    "[--height:var(--toast-frontmost-height,var(--toast-height))]",
    "[--offset-y:calc(var(--toast-offset-y)*-1+calc(var(--toast-index)*var(--gap)*-1)+var(--toast-swipe-movement-y))]",
    "h-(--height) data-expanded:h-(--toast-height)",
    "[transform:translateX(var(--toast-swipe-movement-x))_translateY(calc(var(--toast-swipe-movement-y)-(var(--toast-index)*var(--peek))-(var(--shrink)*var(--height))))_scale(var(--scale))]",
    "data-expanded:[transform:translateX(var(--toast-swipe-movement-x))_translateY(var(--offset-y))]",
    // Fills the space between two messages, so the list stays open while the pointer crosses it.
    "after:absolute after:top-full after:left-0 after:h-[calc(var(--gap)+1px)] after:w-full",
];

const toastMotion = [
    "[transition:transform_350ms_var(--ease-settle),opacity_350ms,height_150ms] motion-reduce:[transition:none]",
    "data-limited:opacity-0 data-starting-style:opacity-0 data-starting-style:[transform:translateY(100%)]",
    "data-ending-style:opacity-0 [&[data-ending-style]:not([data-limited]):not([data-swipe-direction])]:[transform:translateY(100%)]",
    "data-ending-style:data-[swipe-direction=down]:[transform:translateY(calc(var(--toast-swipe-movement-y)+150%))]",
    "data-ending-style:data-[swipe-direction=right]:[transform:translateX(calc(var(--toast-swipe-movement-x)+150%))_translateY(var(--offset-y))]",
];

function ToastList() {
    const { toasts, close } = ToastPrimitive.useToastManager();

    return toasts.map((item) => (
        <ToastPrimitive.Root
            key={item.id}
            toast={item}
            swipeDirection={["down", "right"]}
            data-slot="toast"
            className={cn(
                "pointer-events-auto absolute right-0 bottom-0 z-[calc(1000-var(--toast-index))] w-full origin-bottom rounded-xl border bg-popover text-popover-foreground shadow-overlay select-none",
                "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring",
                toastLayout,
                toastMotion,
            )}
        >
            <ToastPrimitive.Content className="flex h-full items-start gap-3 overflow-hidden py-3 pr-2 pl-4 transition-opacity duration-200 data-behind:opacity-0 data-expanded:opacity-100">
                <div className="flex min-w-0 flex-1 gap-3 py-2">
                    <ToastIcon type={item.type} />

                    <div className="flex min-w-0 flex-1 flex-col gap-0.5 wrap-break-word">
                        <ToastPrimitive.Title className="text-base font-semibold text-pretty" />
                        <ToastPrimitive.Description className="text-sm text-pretty text-muted-foreground" />
                    </div>
                </div>

                <div className="flex shrink-0 items-center gap-1">
                    <ToastPrimitive.Action
                        className="my-1"
                        // After "Undo", the message is not true anymore.
                        onClick={() => close(item.id)}
                        render={<Button variant="secondary" size="sm" />}
                    />

                    <ToastPrimitive.Close
                        aria-label="Close message"
                        className="text-muted-foreground"
                        render={<Button variant="ghost" size="icon" />}
                    >
                        <XIcon aria-hidden="true" />
                    </ToastPrimitive.Close>
                </div>
            </ToastPrimitive.Content>
        </ToastPrimitive.Root>
    ));
}

/**
 * The place where toasts appear. Add it once, in the layout of the pages that show toasts. It is not
 * in the root layout, so public pages stay small. "className" can move it away from other parts.
 */
function Toaster({ className }: { className?: string }) {
    return (
        <ToastPrimitive.Provider toastManager={toast} timeout={SHOW_FOR_MS}>
            <ToastPrimitive.Portal>
                <ToastPrimitive.Viewport
                    className={cn(
                        "pointer-events-none fixed inset-x-4 bottom-4 z-60 mx-auto max-w-sm outline-none sm:right-6 sm:bottom-6 sm:left-auto sm:mx-0 sm:w-96",
                        className,
                    )}
                >
                    <ToastList />
                </ToastPrimitive.Viewport>
            </ToastPrimitive.Portal>
        </ToastPrimitive.Provider>
    );
}

export { Toaster, toast };
