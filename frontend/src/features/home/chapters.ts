/** The parts of the home page. The menus and the footer link to them. */
export const chapters = [
    { id: "together", label: "Collections" },
    { id: "save", label: "Save" },
    { id: "find", label: "Find" },
    { id: "share", label: "Share" },
    { id: "day", label: "Your day" },
    { id: "privacy", label: "Privacy" },
] as const;

export type ChapterId = (typeof chapters)[number]["id"];
