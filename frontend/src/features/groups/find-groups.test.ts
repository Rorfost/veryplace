import { expect, test } from "vitest";
import { findGroups, toGroupName } from "./find-groups";

const groups = [
    { id: "1", name: "Ideas" },
    { id: "2", name: "Work" },
    { id: "3", name: "Homework" },
];

test.each([
    ["", ["Ideas", "Work", "Homework"], false],
    ["work", ["Work", "Homework"], false],
    ["WOR", ["Work", "Homework"], true],
    ["recipes", [], true],
])("finds “%s”", (name, names, isNewName) => {
    const result = findGroups(groups, name);

    expect(result.found.map(({ name }) => name)).toEqual(names);
    expect(result.isNewName).toBe(isNewName);
});

test("cleans a name like the backend", () => {
    expect(toGroupName("tag", "  ##my   plans ")).toBe("my plans");
    expect(toGroupName("tag", "C#")).toBe("C#");
    expect(toGroupName("noteFolder", " #1  ideas")).toBe("#1 ideas");
});
