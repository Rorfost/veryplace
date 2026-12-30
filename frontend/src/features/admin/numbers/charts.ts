import type { BarChart } from "@/components/bar-chart";
import { toSizeTop } from "@/lib/bars";
import { countOf } from "@/lib/count-of";
import { fileSize } from "@/lib/file-size";
import type { DayNumbers } from "./queries";

export type Chart = {
    title: string;
    help: string;
    /** The number of a day. It is also the name of its column in the download. */
    number: Exclude<keyof DayNumbers, "day">;
} & Pick<
    React.ComponentProps<typeof BarChart>,
    "toText" | "toShortText" | "toTop" | "weekValue"
>;

const inBytes = { toText: fileSize, toShortText: fileSize, toTop: toSizeTop };

const counted = (thing: string) => ({
    toText: (count: number) => countOf(count, thing),
});

/** The most interesting ones first. */
export const chartGroups: { title: string; charts: Chart[] }[] = [
    {
        title: "People",
        charts: [
            {
                title: "Visits",
                help: "How often a browser opened VeryPlace.",
                number: "visits",
                ...counted("visit"),
            },
            {
                title: "Active users",
                help: "Users who opened VeryPlace on a day. The sum counts somebody again on each day.",
                number: "activeUsers",
                ...counted("user"),
            },
            {
                title: "New users",
                help: "People who confirmed a new account.",
                number: "newUsers",
                ...counted("user"),
            },
        ],
    },
    {
        title: "Sharing",
        charts: [
            {
                title: "New shared things",
                help: "Also from people without an account.",
                number: "newItems",
                ...counted("thing"),
            },
            {
                title: "Opens",
                help: "How often people opened something.",
                number: "opens",
                ...counted("open"),
            },
        ],
    },
    {
        title: "What people save",
        charts: [
            {
                title: "New collections",
                help: "Without the ones that somebody deleted on the same day. The same is true below.",
                number: "newCollections",
                ...counted("collection"),
            },
            {
                title: "New notes",
                help: "Notes that somebody started.",
                number: "newNotes",
                ...counted("note"),
            },
            {
                title: "New files",
                help: "Uploaded files.",
                number: "newFiles",
                ...counted("file"),
            },
            {
                title: "New tasks",
                help: "Tasks that somebody added.",
                number: "newTasks",
                ...counted("task"),
            },
            {
                title: "New bookmarks",
                help: "Saved websites.",
                number: "newBookmarks",
                ...counted("bookmark"),
            },
        ],
    },
    {
        title: "Space",
        charts: [
            {
                title: "Traffic",
                help: "Uploads and downloads of files.",
                number: "trafficBytes",
                ...inBytes,
            },
            {
                title: "Files and photos",
                help: "Their space at the end of each day.",
                number: "storageBytes",
                weekValue: "last",
                ...inBytes,
            },
            {
                title: "Database",
                help: "Its size at the end of each day.",
                number: "databaseBytes",
                weekValue: "last",
                ...inBytes,
            },
        ],
    },
];
