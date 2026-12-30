import { ChevronDownIcon, UserMinusIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
    Menu,
    MenuChoiceItem,
    MenuContent,
    MenuItem,
    MenuSeparator,
    MenuTrigger,
} from "@/components/ui/menu";
import type { AccessKind, GivenRight } from "../queries";

const names: Record<GivenRight, string> = {
    VIEW: "Can view",
    EDIT: "Can edit",
};

export const nameOfRight = (right: string) =>
    right === "EDIT" ? names.EDIT : names.VIEW;

/** Nobody can change a file, so people can only view it. */
const rightsFor = (kind: AccessKind): GivenRight[] =>
    kind === "FILE" ? ["VIEW"] : ["VIEW", "EDIT"];

type RightMenuProps = {
    kind: AccessKind;
    right: GivenRight;
    onChoose: (right: GivenRight) => void;
    /** Whose right it is, for screen readers. */
    label: string;
    isLoading?: boolean;
    /** Only for somebody who is in the list already. */
    onRemove?: () => void;
};

/** What a person can do with a thing. */
export function RightMenu({
    kind,
    right,
    onChoose,
    label,
    isLoading,
    onRemove,
}: RightMenuProps) {
    return (
        <Menu>
            <MenuTrigger
                aria-label={`${label}: ${names[right]}`}
                render={
                    <Button
                        variant={onRemove ? "ghost" : "outline"}
                        loading={isLoading}
                        className="px-3"
                    />
                }
            >
                {names[right]}
                <ChevronDownIcon aria-hidden="true" />
            </MenuTrigger>

            <MenuContent align="end">
                {rightsFor(kind).map((choice) => (
                    <MenuChoiceItem
                        key={choice}
                        checked={choice === right}
                        onClick={() => choice !== right && onChoose(choice)}
                    >
                        {names[choice]}
                    </MenuChoiceItem>
                ))}

                {onRemove && (
                    <>
                        <MenuSeparator />
                        <MenuItem onClick={onRemove}>
                            <UserMinusIcon aria-hidden="true" />
                            Remove
                        </MenuItem>
                    </>
                )}
            </MenuContent>
        </Menu>
    );
}
