import { FolderIcon, type LucideIcon, TagIcon } from "lucide-react";
import { api, type ApiErrorCode } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";

/** Notes and bookmarks have their own folders. */
export type FolderKind = "noteFolder" | "bookmarkFolder";

/** The user sorts things with groups. A thing has one folder, and many tags. All things share the tags. */
export type GroupKind = FolderKind | "tag";

export type Group = {
    id: string;
    name: string;
    /** How many things it has. Only folders know it. */
    count?: number;
};

type GroupKindInfo = {
    icon: LucideIcon;
    /** Also its name in the address, such as "?folder=1". */
    word: "folder" | "tag";
    /** What "count" counts. */
    thing: string;
    /** Such as "Folders". */
    title: string;
    /** Such as "All folders". */
    all: string;
    /** Such as "Edit folders". */
    edit: string;
    /** The same limit as in the backend. */
    maxLength: number;
    /** What happens with the things in a deleted group. */
    afterDelete: string;
    nameTaken: ApiErrorCode;

    load: (signal?: AbortSignal) => Promise<Group[]>;
    create: (name: string) => Promise<Group>;
    rename: (id: string, name: string) => Promise<Group>;
    remove: (id: string) => Promise<void>;
};

const folderWords = {
    icon: FolderIcon,
    word: "folder",
    title: "Folders",
    all: "All folders",
    edit: "Edit folders",
    maxLength: 60,
} as const;

/** All kinds work the same way, and only their words and addresses are different. */
export const groupKinds: Record<GroupKind, GroupKindInfo> = {
    noteFolder: {
        ...folderWords,
        thing: "note",
        afterDelete:
            "The notes in it are not deleted. They will be in no folder.",
        nameTaken: "NOTE_FOLDER_NAME_TAKEN",

        load: async (signal) => {
            const { items } = await api.get("/note-folders", { signal });

            return items.map(({ notes, ...folder }) => ({
                ...folder,
                count: notes,
            }));
        },
        create: (name) => api.post("/note-folders", { name }),
        rename: (folderId, name) =>
            api.patch(withIds("/note-folders/{folderId}", { folderId }), {
                name,
            }),
        remove: (folderId) =>
            api.delete(withIds("/note-folders/{folderId}", { folderId })),
    },

    bookmarkFolder: {
        ...folderWords,
        thing: "bookmark",
        afterDelete:
            "The bookmarks in it are not deleted. They will be in no folder.",
        nameTaken: "BOOKMARK_FOLDER_NAME_TAKEN",

        load: async (signal) => {
            const { items } = await api.get("/bookmark-folders", { signal });

            return items.map(({ bookmarks, ...folder }) => ({
                ...folder,
                count: bookmarks,
            }));
        },
        create: (name) => api.post("/bookmark-folders", { name }),
        rename: (folderId, name) =>
            api.patch(withIds("/bookmark-folders/{folderId}", { folderId }), {
                name,
            }),
        remove: (folderId) =>
            api.delete(withIds("/bookmark-folders/{folderId}", { folderId })),
    },

    tag: {
        icon: TagIcon,
        word: "tag",
        thing: "thing",
        title: "Tags",
        all: "All tags",
        edit: "Edit tags",
        maxLength: 40,
        afterDelete:
            "The notes, tasks and bookmarks with it are not deleted. They only lose this tag.",
        nameTaken: "TAG_NAME_TAKEN",

        load: async (signal) => (await api.get("/tags", { signal })).items,
        create: (name) => api.post("/tags", { name }),
        rename: (tagId, name) =>
            api.patch(withIds("/tags/{tagId}", { tagId }), { name }),
        remove: (tagId) => api.delete(withIds("/tags/{tagId}", { tagId })),
    },
};
