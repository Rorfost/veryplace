import { useState } from "react";
import Link from "next/link";
import { cn } from "cn";
import { ArrowDownIcon, ArrowUpIcon, PlusIcon, XIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { addressOf, itemIcons, toItemKind } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { useShowOnProfile, useSortProfileThings } from "../mutations";
import type { MyProfileThing, ProfileThingKind } from "../queries";
import { AddThingsDialog } from "./add-things-dialog";
import { EditorSection } from "./editor-section";

const whyHiddenTexts = {
    LINK_OFF: "Hidden now, because its link is off",
    PROTECTED:
        "Hidden now, because its link has a password, an end date or a limit",
    STOPPED: "Hidden, because we stopped its link",
} satisfies Record<NonNullable<MyProfileThing["whyHidden"]>, string>;

/** What the user shows on the page. The order is the one that visitors see. */
export function ThingsSection({ things }: { things: MyProfileThing[] }) {
    const [isAdding, setIsAdding] = useState(false);
    const show = useShowOnProfile();
    const sort = useSortProfileThings();

    function moveBy(index: number, steps: number) {
        const ids = things.map(({ id }) => id);
        const [moved] = ids.splice(index, 1);
        ids.splice(index + steps, 0, moved);

        sort.mutate(ids, { onError: showProblem });
    }

    return (
        <EditorSection
            title="What you share"
            help="Collections, notes, files, short links and texts that everybody may open. Nothing comes here by itself."
        >
            {things.length > 0 && (
                <ul className="mb-5 border-t">
                    {things.map((thing, index) => {
                        const kind = toItemKind(thing.kind);
                        const name = thing.name ?? `Empty ${kind}`;

                        return (
                            <li
                                key={thing.id}
                                className="flex flex-wrap items-center gap-x-4 border-b py-3"
                            >
                                <IconBox
                                    icon={itemIcons[kind]}
                                    tone={thing.whyHidden ? "quiet" : "soft"}
                                />
                                <div className="min-w-0 flex-1">
                                    <Link
                                        href={addressOf(kind, thing.id)}
                                        dir="auto"
                                        className={cn(
                                            "line-clamp-2 rounded-sm font-semibold wrap-anywhere hover:underline focus-visible:outline-2 focus-visible:outline-ring",
                                            thing.whyHidden &&
                                                "text-muted-foreground",
                                        )}
                                    >
                                        {name}
                                    </Link>
                                    <p className="text-sm text-pretty text-muted-foreground first-letter:uppercase">
                                        {thing.whyHidden
                                            ? whyHiddenTexts[thing.whyHidden]
                                            : kind}
                                    </p>
                                </div>
                                <div className="-mr-2.5 flex max-sm:w-full max-sm:justify-end">
                                    <Button
                                        variant="ghost"
                                        size="icon"
                                        aria-label={`Move ${name} up`}
                                        disabled={index === 0}
                                        onClick={() => moveBy(index, -1)}
                                    >
                                        <ArrowUpIcon aria-hidden="true" />
                                    </Button>
                                    <Button
                                        variant="ghost"
                                        size="icon"
                                        aria-label={`Move ${name} down`}
                                        disabled={index === things.length - 1}
                                        onClick={() => moveBy(index, 1)}
                                    >
                                        <ArrowDownIcon aria-hidden="true" />
                                    </Button>
                                    <Button
                                        variant="ghost"
                                        size="icon"
                                        aria-label={`Take ${name} off the page`}
                                        onClick={() =>
                                            show.mutate(
                                                {
                                                    kind: thing.kind as ProfileThingKind,
                                                    thingId: thing.id,
                                                    isShown: false,
                                                },
                                                { onError: showProblem },
                                            )
                                        }
                                    >
                                        <XIcon aria-hidden="true" />
                                    </Button>
                                </div>
                            </li>
                        );
                    })}
                </ul>
            )}

            <Button variant="outline" onClick={() => setIsAdding(true)}>
                <PlusIcon aria-hidden="true" />
                Add something
            </Button>

            <AddThingsDialog
                things={things}
                isOpen={isAdding}
                onOpenChange={setIsAdding}
            />
        </EditorSection>
    );
}
