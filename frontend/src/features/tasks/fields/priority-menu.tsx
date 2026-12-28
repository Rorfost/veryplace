import { FlagIcon } from "lucide-react";
import {
    Menu,
    MenuChoiceItem,
    MenuContent,
    MenuTrigger,
} from "@/components/ui/menu";
import { priorities } from "../priorities";
import type { Priority } from "../queries";

type PriorityMenuProps = {
    /** The button that opens it. */
    trigger: React.ReactElement;
    chosen?: Priority;
    onChoose: (priority: Priority | undefined) => void;
    /** Such as "All priorities", for a filter. */
    all?: string;
};

/** Chooses how important a task is, or which ones a list shows. */
export function PriorityMenu({
    trigger,
    chosen,
    onChoose,
    all,
}: PriorityMenuProps) {
    return (
        <Menu>
            <MenuTrigger render={trigger} />

            <MenuContent>
                {all && (
                    <MenuChoiceItem
                        checked={chosen === undefined}
                        onClick={() => onChoose(undefined)}
                    >
                        {all}
                    </MenuChoiceItem>
                )}

                {priorities.map(({ priority, name, look }) => (
                    <MenuChoiceItem
                        key={priority}
                        checked={priority === chosen}
                        onClick={() => onChoose(priority)}
                    >
                        <span aria-hidden="true" className={look}>
                            <FlagIcon className="size-5 fill-[inherit]" />
                        </span>
                        {name}
                    </MenuChoiceItem>
                ))}
            </MenuContent>
        </Menu>
    );
}
