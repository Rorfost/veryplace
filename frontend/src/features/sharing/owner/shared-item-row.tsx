import type { LucideIcon } from "lucide-react";
import { ItemRow } from "@/components/item-row";
import { CopyButton } from "@/components/ui/copy-button";
import { describeOpens, describeState, type SharedItem } from "./item-state";

type SharedItemRowProps = {
    icon: LucideIcon;
    item: SharedItem;
    /** The page of the item. */
    href: string;
    title: string;
    /** One line, such as the page that a link opens. */
    details: string;
    /** What the button copies. */
    url: string;
    /** When the list arrived, in milliseconds. */
    now: number;
};

/** One line in the list of links or texts. */
export function SharedItemRow({
    item,
    title,
    url,
    now,
    ...row
}: SharedItemRowProps) {
    return (
        <ItemRow
            {...row}
            title={title}
            isQuiet={item.status !== "ACTIVE"}
            side={[describeOpens(item), describeState(item, now)]}
            action={
                item.status !== "BLOCKED" && (
                    <CopyButton
                        text={url}
                        label={`Copy link ${title}`}
                        hasOnlyIcon
                        variant="ghost"
                    />
                )
            }
        />
    );
}
