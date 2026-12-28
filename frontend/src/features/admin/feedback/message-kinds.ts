import { BugIcon, LightbulbIcon, MessageSquareIcon } from "lucide-react";

/** What a message from a user is about. */
export const messageKinds = {
    PROBLEM: { name: "Problem", icon: BugIcon },
    IDEA: { name: "Idea", icon: LightbulbIcon },
    OTHER: { name: "Something else", icon: MessageSquareIcon },
};
