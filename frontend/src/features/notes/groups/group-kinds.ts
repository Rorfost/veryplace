import { FolderIcon, type LucideIcon, TagIcon } from "lucide-react";
import { api, type ApiErrorCode } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";

/** The user sorts notes with two kinds of groups. A note has one folder, and many tags. Tasks use the same tags. */
export type GroupKind = "folder" | "tag";

export type Group = {
    id: string;
    name: string;
    /** How many notes it has. Only folders know it. */
    notes?: number;
};

type GroupKindInfo = {
    icon: LucideIcon;
    /** Such as "Folders". */
    title: string;
    /** Such as "All folders". */
    all: string;
    /** Such as "Edit folders". */
    edit: string;
    /** The same limit as in the backend. */
    maxLength: number;
    /** What happens with the notes and tasks of a deleted group. */
    afterDelete: string;
    nameTaken: ApiErrorCode;

    load: (signal?: AbortSignal) => Promise<{ items: Group[] }>;
    create: (name: string) => Promise<Group>;
    rename: (id: string, name: string) => Promise<Group>;
    remove: (id: string) => Promise<void>;
};

/** Both kinds work the same way, and only their words and addresses are different. */
export const groupKinds: Record<GroupKind, GroupKindInfo> = {
    folder: {
        icon: FolderIcon,
        title: "Folders",
        all: "All folders",
        edit: "Edit folders",
        maxLength: 60,
        afterDelete:
            "The notes in it are not deleted. They will be in no folder.",
        nameTaken: "NOTE_FOLDER_NAME_TAKEN",

        load: (signal) => api.get("/note-folders", { signal }),
        create: (name) => api.post("/note-folders", { name }),
        rename: (folderId, name) =>
            api.patch(withIds("/note-folders/{folderId}", { folderId }), {
                name,
            }),
        remove: (folderId) =>
            api.delete(withIds("/note-folders/{folderId}", { folderId })),
    },

    tag: {
        icon: TagIcon,
        title: "Tags",
        all: "All tags",
        edit: "Edit tags",
        maxLength: 40,
        afterDelete:
            "The notes and tasks with it are not deleted. They only lose this tag.",
        nameTaken: "TAG_NAME_TAKEN",

        load: (signal) => api.get("/tags", { signal }),
        create: (name) => api.post("/tags", { name }),
        rename: (tagId, name) =>
            api.patch(withIds("/tags/{tagId}", { tagId }), { name }),
        remove: (tagId) => api.delete(withIds("/tags/{tagId}", { tagId })),
    },
};
