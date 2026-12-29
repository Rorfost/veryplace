import { cn } from "cn";
import { type ItemKind, itemIcons } from "@/components/item-kinds";
import { Leaf, Shelf } from "@/components/leaf";

const kinds: ItemKind[] = ["link", "note", "task", "file"];

/**
 * The link of the guest stands on the line, and the other things wait behind it. They come up when
 * somebody is about to use a link with "data-opens-all" in the same "group". It is a picture only,
 * so say the same in words next to it.
 */
export function WaitingLeaves() {
    return (
        <Shelf className="mt-6 gap-4">
            {kinds.map((kind, index) => {
                const Icon = itemIcons[kind];

                return (
                    <div
                        key={kind}
                        style={{ transitionDelay: `${index * 60}ms` }}
                        className={cn(
                            "transition-[translate] duration-500 ease-settle motion-reduce:transition-none",
                            index > 0 &&
                                "translate-y-11 group-has-[[data-opens-all]:focus-visible]:translate-y-0 group-has-[[data-opens-all]:hover]:translate-y-0",
                        )}
                    >
                        <Leaf layer={(index + 2) % 4}>
                            <Icon />
                        </Leaf>
                    </div>
                );
            })}
        </Shelf>
    );
}
