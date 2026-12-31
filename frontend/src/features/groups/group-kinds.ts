import { type LucideIcon, TagIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { COLLECTION_LIST_KEY } from "@/features/collections/queries";
import { api } from "@/lib/api-client";

/** The user finds things again with groups. A thing can be in many collections, and have many tags. */
export type GroupKind = "collection" | "tag";

export type Group = { id: string; name: string };

type GroupKindInfo = {
    icon: LucideIcon;
    /** Also its name in the address, such as "?tag=1". */
    word: GroupKind;
    /** Such as "Tags". */
    title: string;
    /** Such as "All tags". */
    all: string;
    /** The same limit as in the backend. */
    maxLength: number;

    queryKey: string[];
    load: (signal?: AbortSignal) => Promise<Group[]>;
    create: (name: string) => Promise<Group>;
};

/** Both kinds work the same way, and only their words and addresses are different. */
export const groupKinds: Record<GroupKind, GroupKindInfo> = {
    collection: {
        icon: itemIcons.collection,
        word: "collection",
        title: "Collections",
        all: "All collections",
        maxLength: 80,

        queryKey: COLLECTION_LIST_KEY,
        load: async (signal) =>
            (await api.get("/collections", { signal })).items,
        create: (name) => api.post("/collections", { name }),
    },

    tag: {
        icon: TagIcon,
        word: "tag",
        title: "Tags",
        all: "All tags",
        maxLength: 40,

        queryKey: ["tags"],
        load: async (signal) => (await api.get("/tags", { signal })).items,
        create: (name) => api.post("/tags", { name }),
    },
};
