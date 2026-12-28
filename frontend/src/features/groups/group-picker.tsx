"use client";

import { useState } from "react";
import { PlusIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
    Picker,
    PickerContent,
    PickerInput,
    PickerItem,
    PickerList,
    PickerTrigger,
} from "@/components/ui/picker";
import { LoadingIndicator } from "@/components/ui/spinner";
import { showProblem } from "@/components/show-problem";
import { type GroupKind, groupKinds } from "./group-kinds";
import { useCreateGroup, useGroups } from "./group-queries";
import { findGroups, toGroupName } from "./find-groups";

/** These two choices are not groups. No group has such an ID. */
const NONE = "none";
const CREATE = "create";

type GroupPickerProps = {
    kind: GroupKind;
    /** The button that opens it. */
    trigger: React.ReactElement;
    /** The IDs of the chosen groups. */
    chosen: string[];
    onChoose: (ids: string[]) => void;
    /** Such as "No folder". With it, the user chooses only one. */
    none?: string;
    /** The most that the user can choose. */
    max?: number;
    /** Opens the place to rename and delete groups. */
    onEdit?: () => void;
};

/** Finds a folder or a tag while the user types, or creates a new one with that name. */
export function GroupPicker({
    kind,
    trigger,
    chosen,
    onChoose,
    none,
    max = Infinity,
    onEdit,
}: GroupPickerProps) {
    const { icon: Icon, word, edit, maxLength } = groupKinds[kind];
    const isSingle = none !== undefined;

    const groups = useGroups(kind);
    const create = useCreateGroup(kind);
    const [isOpen, setIsOpen] = useState(false);
    const [typed, setTyped] = useState("");

    const name = toGroupName(kind, typed);
    const { found, isNewName } = findGroups(groups.data ?? [], name);

    const items = [
        ...(isSingle && !name ? [NONE] : []),
        ...found.map(({ id }) => id),
        ...(groups.data && isNewName ? [CREATE] : []),
    ];

    async function choose(value: string | string[] | null) {
        // A second click on the only chosen one changes nothing.
        const ids = value === null ? chosen : [value].flat();

        setTyped("");

        if (!ids.includes(CREATE)) {
            onChoose(ids.filter((id) => id !== NONE));
            return;
        }

        try {
            const group = await create.mutateAsync(name);
            onChoose(isSingle ? [group.id] : [...chosen, group.id]);
        } catch (error) {
            showProblem(error as Error);
        }
    }

    return (
        <Picker<string, boolean>
            multiple={!isSingle}
            items={items}
            // We look for the names by ourselves, because the list has only IDs.
            filter={null}
            autoHighlight
            value={isSingle ? (chosen[0] ?? NONE) : chosen}
            onValueChange={choose}
            inputValue={typed}
            onInputValueChange={setTyped}
            open={isOpen}
            onOpenChange={(open, { reason, cancel }) => {
                // The user often chooses more than one tag.
                if (!isSingle && reason === "item-press") {
                    cancel();
                    return;
                }

                setIsOpen(open);
            }}
        >
            <PickerTrigger render={trigger} />

            <PickerContent aria-label={`Choose a ${word}`}>
                <PickerInput
                    aria-label={`Find or create a ${word}`}
                    placeholder={`Find or create a ${word}`}
                    maxLength={maxLength}
                />

                {groups.isPending && (
                    <LoadingIndicator className="p-4">
                        Loading…
                    </LoadingIndicator>
                )}

                {groups.isLoadingError && (
                    <div className="flex flex-col items-start gap-3 p-4">
                        <p role="alert">{groups.error.message}</p>
                        <Button
                            variant="outline"
                            size="sm"
                            loading={groups.isFetching}
                            onClick={() => groups.refetch()}
                        >
                            Try again
                        </Button>
                    </div>
                )}

                {groups.data?.length === 0 && !name && (
                    <p className="px-4.5 pt-4 pb-3 text-muted-foreground">
                        You have no {word}s yet. Type a name to create your
                        first one.
                    </p>
                )}

                <PickerList>
                    {(id: string) => {
                        if (id === NONE) {
                            return (
                                <PickerItem key={id} value={id}>
                                    {none}
                                </PickerItem>
                            );
                        }

                        if (id === CREATE) {
                            return (
                                <PickerItem key={id} value={id}>
                                    <PlusIcon aria-hidden="true" />
                                    <span className="min-w-0 truncate">
                                        Create “{name}”
                                    </span>
                                </PickerItem>
                            );
                        }

                        const group = found.find((group) => group.id === id)!;

                        return (
                            <PickerItem
                                key={id}
                                value={id}
                                disabled={
                                    chosen.length >= max && !chosen.includes(id)
                                }
                            >
                                <Icon aria-hidden="true" />
                                <span dir="auto" className="min-w-0 truncate">
                                    {group.name}
                                </span>
                                {group.count !== undefined && (
                                    <span className="text-sm text-muted-foreground tabular-nums">
                                        {group.count}
                                    </span>
                                )}
                            </PickerItem>
                        );
                    }}
                </PickerList>

                {chosen.length >= max && (
                    <p className="border-t px-4.5 py-3 text-sm text-muted-foreground">
                        You can choose up to {max} {word}s.
                    </p>
                )}

                {onEdit && groups.data && groups.data.length > 0 && (
                    <div className="border-t p-1.5">
                        <Button
                            variant="ghost"
                            className="w-full justify-start px-3 text-muted-foreground"
                            onClick={() => {
                                setIsOpen(false);
                                onEdit();
                            }}
                        >
                            {edit}
                        </Button>
                    </div>
                )}
            </PickerContent>
        </Picker>
    );
}
