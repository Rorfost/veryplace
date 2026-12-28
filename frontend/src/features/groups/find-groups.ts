import type { Group, GroupKind } from "./group-kinds";

/** The name that the backend saves for these typed letters. */
export function toGroupName(kind: GroupKind, typed: string) {
    const name = typed.trim().replace(/\s+/g, " ");

    // Many people write "#work", and mean the tag "work".
    return kind === "tag" ? name.replace(/^#+\s*/, "") : name;
}

/** Finds a part of a name. Capital letters do not matter. */
export function findGroups(groups: Group[], name: string) {
    const wanted = name.toLocaleLowerCase();
    const lowerName = (group: Group) => group.name.toLocaleLowerCase();

    return {
        found: groups.filter((group) => lowerName(group).includes(wanted)),
        /** True when the user can create a group with this name. */
        isNewName:
            wanted !== "" &&
            groups.every((group) => lowerName(group) !== wanted),
    };
}
