import { UserRoundIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";

/** The kinds of things that people share. A profile only comes in reports. */
export const sharedItemLooks = {
    LINK: { name: "Short link", names: "Links", icon: itemIcons.link },
    TEXT: { name: "Text", names: "Texts", icon: itemIcons.text },
    SECRET: { name: "Secret", names: "Secrets", icon: itemIcons.secret },
    NOTE: { name: "Note", names: "Notes", icon: itemIcons.note },
    FILE: { name: "File", names: "Files", icon: itemIcons.file },
    COLLECTION: {
        name: "Collection",
        names: "Collections",
        icon: itemIcons.collection,
    },
    PROFILE: { name: "Public profile", names: "Profiles", icon: UserRoundIcon },
};
