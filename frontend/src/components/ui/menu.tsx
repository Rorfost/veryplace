"use client";

import Link from "next/link";
import { Menu as MenuPrimitive } from "@base-ui/react/menu";
import { cn } from "cn";
import { SwitchMark } from "@/components/ui/switch-mark";

/** A small list of actions that opens from a button. The arrow keys move inside it. */
function Menu(props: MenuPrimitive.Root.Props) {
    return <MenuPrimitive.Root modal={false} {...props} />;
}

function MenuTrigger(props: MenuPrimitive.Trigger.Props) {
    return <MenuPrimitive.Trigger data-slot="menu-trigger" {...props} />;
}

function MenuContent({
    className,
    side,
    align = "start",
    finalFocus,
    children,
}: Pick<MenuPrimitive.Popup.Props, "className" | "children" | "finalFocus"> &
    Pick<MenuPrimitive.Positioner.Props, "side" | "align">) {
    return (
        <MenuPrimitive.Portal>
            <MenuPrimitive.Positioner
                side={side}
                align={align}
                sideOffset={8}
                collisionPadding={8}
                className="z-50 outline-none"
            >
                <MenuPrimitive.Popup
                    data-slot="menu-content"
                    finalFocus={finalFocus}
                    className={cn(
                        "max-h-(--available-height) w-max max-w-(--available-width) min-w-[max(15rem,var(--anchor-width))] origin-(--transform-origin) overflow-y-auto rounded-xl border bg-popover p-1.5 text-popover-foreground shadow-overlay outline-none",
                        "transition-[opacity,scale] duration-150 ease-settle data-ending-style:scale-97 data-ending-style:opacity-0 data-starting-style:scale-97 data-starting-style:opacity-0 motion-reduce:transition-none",
                        className,
                    )}
                >
                    {children}
                </MenuPrimitive.Popup>
            </MenuPrimitive.Positioner>
        </MenuPrimitive.Portal>
    );
}

const menuItem =
    "flex min-h-control cursor-pointer items-center gap-2.5 rounded-md px-2.5 font-medium select-none focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring data-disabled:cursor-not-allowed data-disabled:opacity-50 data-highlighted:bg-accent aria-current:bg-soft aria-current:text-soft-foreground [&>svg]:size-5 [&>svg]:shrink-0 not-aria-current:[&>svg]:text-muted-foreground";

function MenuItem({ className, ...props }: MenuPrimitive.Item.Props) {
    return (
        <MenuPrimitive.Item
            data-slot="menu-item"
            className={cn(menuItem, className)}
            {...props}
        />
    );
}

/** Opens another page and closes the menu. */
function MenuLinkItem({
    className,
    href,
    prefetch,
    ...props
}: Omit<MenuPrimitive.LinkItem.Props, "render"> &
    Pick<React.ComponentProps<typeof Link>, "prefetch"> & { href: string }) {
    return (
        <MenuPrimitive.LinkItem
            data-slot="menu-link-item"
            closeOnClick
            render={<Link href={href} prefetch={prefetch} />}
            className={cn(menuItem, className)}
            {...props}
        />
    );
}

/** Turns something on and off. The menu stays open, so the user sees the change. */
function MenuSwitchItem({
    className,
    children,
    checked = false,
    ...props
}: MenuPrimitive.CheckboxItem.Props) {
    return (
        <MenuPrimitive.CheckboxItem
            data-slot="menu-switch-item"
            checked={checked}
            className={cn(menuItem, className)}
            {...props}
        >
            {children}

            <span className="ml-auto pl-3">
                <SwitchMark isOn={checked} />
            </span>
        </MenuPrimitive.CheckboxItem>
    );
}

/** One of several choices. The menu closes, and the chosen one has another look. */
function MenuChoiceItem({
    className,
    ...props
}: Omit<MenuPrimitive.CheckboxItem.Props, "onCheckedChange">) {
    return (
        <MenuPrimitive.CheckboxItem
            data-slot="menu-choice-item"
            closeOnClick
            className={cn(
                menuItem,
                "data-checked:bg-soft data-checked:text-soft-foreground data-checked:[&>svg]:text-soft-foreground",
                className,
            )}
            {...props}
        />
    );
}

function MenuSeparator() {
    return (
        <MenuPrimitive.Separator
            data-slot="menu-separator"
            className="my-1.5 border-t"
        />
    );
}

export {
    Menu,
    MenuChoiceItem,
    MenuContent,
    MenuItem,
    MenuLinkItem,
    MenuSeparator,
    MenuSwitchItem,
    MenuTrigger,
};
