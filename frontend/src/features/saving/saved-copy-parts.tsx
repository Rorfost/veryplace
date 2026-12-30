import { addressOf, toItemKind } from "@/components/item-kinds";
import { ButtonLink } from "@/components/ui/button-link";
import { countOf } from "@/lib/count-of";
import type { SavedCopy } from "./use-save-copy";

export const ABOUT_THE_COPY =
    "It is yours now, and only you see it. What others change later does not come over.";

const reasons: Record<SavedCopy["leftOut"][number]["reason"], string> = {
    NO_SPACE: "you do not have enough space for this file",
    PROTECTED: "it has a password, or it is closed",
    COPIES_OFF: "its owner does not allow copies",
};

export function OpenCopy({ copy }: { copy: SavedCopy }) {
    return (
        <ButtonLink href={addressOf(toItemKind(copy.kind), copy.id)}>
            Open it
        </ButtonLink>
    );
}

/** The things of a collection that have no copy, so nobody finds it out much later. */
export function LeftOut({ leftOut }: Pick<SavedCopy, "leftOut">) {
    if (leftOut.length === 0) {
        return null;
    }

    return (
        <div className="rounded-lg bg-muted px-4 py-3">
            <p className="font-medium">
                {countOf(leftOut.length, "thing")} did not come along
            </p>
            <ul className="mt-1 flex max-h-48 flex-col gap-1 overflow-y-auto text-sm text-muted-foreground">
                {leftOut.map(({ name, reason }, index) => (
                    <li key={index} className="wrap-anywhere">
                        <span dir="auto" className="text-foreground">
                            {name ?? "Something protected"}
                        </span>
                        : {reasons[reason]}
                    </li>
                ))}
            </ul>
        </div>
    );
}
