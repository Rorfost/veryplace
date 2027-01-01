import type { LucideIcon } from "lucide-react";
import { FilterButton } from "@/components/filter-button";
import {
    Menu,
    MenuChoiceItem,
    MenuContent,
    MenuTrigger,
} from "@/components/ui/menu";

type FilterMenuProps<Value extends string> = {
    icon: LucideIcon;
    /** What the filter is about, such as "Kind". The button shows it while nothing is chosen. */
    title: string;
    /** The same for screen readers, when the title is already a choice, such as "Order". */
    label?: string;
    /** The choice without a filter, such as "All kinds". */
    all: string;
    options: readonly { value: Value; name: string; icon?: LucideIcon }[];
    chosen?: Value;
    onChoose: (value: Value | undefined) => void;
};

/** A filter above a list, with one choice out of a few. */
export function FilterMenu<Value extends string>({
    icon,
    title,
    label = title,
    all,
    options,
    chosen,
    onChoose,
}: FilterMenuProps<Value>) {
    const chosenName = options.find(({ value }) => value === chosen)?.name;

    return (
        <Menu>
            <MenuTrigger
                render={
                    <FilterButton
                        icon={icon}
                        aria-label={`${label}: ${chosenName ?? all}`}
                        isOn={chosen !== undefined}
                    >
                        {chosenName ?? title}
                    </FilterButton>
                }
            />

            <MenuContent>
                <MenuChoiceItem
                    checked={chosen === undefined}
                    onClick={() => onChoose(undefined)}
                >
                    {all}
                </MenuChoiceItem>

                {options.map(({ value, name, icon: Icon }) => (
                    <MenuChoiceItem
                        key={value}
                        checked={value === chosen}
                        onClick={() => onChoose(value)}
                    >
                        {Icon && <Icon aria-hidden="true" />}
                        {name}
                    </MenuChoiceItem>
                ))}
            </MenuContent>
        </Menu>
    );
}
