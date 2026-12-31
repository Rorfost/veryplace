import Link from "next/link";
import { addressOf, itemIcons, nameOfKind } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { inCollection } from "@/features/collections/describe-thing";
import { SeenByOthers } from "@/features/collections/share/seen-by-others";
import { countOf } from "@/lib/count-of";
import { withoutScheme } from "@/lib/short-address";
import { type AddedThing, type NewKind, toReference } from "./things";

/** What else the user could have meant. */
const otherKinds: Record<NewKind, NewKind[]> = {
    note: ["task"],
    task: ["note"],
    bookmark: ["link", "note"],
    link: ["bookmark", "note"],
};

/** A short link belongs to one person, so it cannot be made for somebody else. */
const choicesFor = ({ kind, isOthers }: AddedThing) =>
    otherKinds[kind].filter((other) => !isOthers || other !== "link");

const nameOf: Record<NewKind, string> = {
    note: "note",
    task: "task",
    bookmark: "bookmark",
    link: "short link",
};

type AddedThingsProps = {
    things: AddedThing[];
    isWorking: boolean;
    onUndo: () => void;
    onChange: (thing: AddedThing, kind: NewKind) => void;
};

/** Says what the text became. One click takes it back, or makes something else from it. */
export function AddedThings({
    things,
    isWorking,
    onUndo,
    onChange,
}: AddedThingsProps) {
    const [thing] = things;
    const isOne = things.length === 1;
    const Icon = thing && itemIcons[thing.kind];

    return (
        <div role="status">
            {thing && (
                <div className="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 pl-4 motion-safe:animate-appear">
                    <p className="flex max-w-full min-w-0 flex-1 basis-60 items-center gap-2.5">
                        <Icon
                            aria-hidden="true"
                            className="size-4 shrink-0 text-muted-foreground"
                        />
                        {isOne ? (
                            <span className="min-w-0 truncate">
                                <span className="font-medium">
                                    {thing.isNew
                                        ? `${nameOfKind(thing.kind)} saved:`
                                        : "You already have this bookmark:"}
                                </span>{" "}
                                <ThingName thing={thing} />
                            </span>
                        ) : (
                            <span className="font-medium">
                                {countOf(things.length, "bookmark")} saved
                            </span>
                        )}
                    </p>

                    <div className="-ml-2.5 flex flex-wrap items-center">
                        {isOne &&
                            choicesFor(thing).map((kind) => (
                                <Button
                                    key={kind}
                                    variant="ghost"
                                    size="sm"
                                    disabled={isWorking}
                                    onClick={() => onChange(thing, kind)}
                                >
                                    Make it a {nameOf[kind]}
                                </Button>
                            ))}

                        {things.some(({ isNew }) => isNew) && (
                            <Button
                                variant="ghost"
                                size="sm"
                                disabled={isWorking}
                                onClick={onUndo}
                            >
                                Undo
                            </Button>
                        )}
                    </div>

                    {isOne && thing.collectionId && !thing.isOthers && (
                        <div className="basis-full pl-6.5">
                            <SeenByOthers
                                key={thing.id}
                                thing={toReference(thing)}
                                collectionId={thing.collectionId}
                            />
                        </div>
                    )}
                </div>
            )}
        </div>
    );
}

function ThingName({ thing }: { thing: AddedThing }) {
    const { kind, id, text, collectionId } = thing;
    const name =
        kind === "bookmark" || kind === "link"
            ? withoutScheme(text)
            : text.split("\n")[0];

    // A bookmark has no page of its own.
    return kind === "bookmark" ? (
        <span dir="auto">{name}</span>
    ) : (
        <Link
            href={inCollection(addressOf(kind, id), collectionId)}
            dir="auto"
            className="text-link underline underline-offset-4"
        >
            {name}
        </Link>
    );
}
