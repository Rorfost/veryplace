import { toast } from "@/components/ui/toast";

/** For an action that failed, when the page has no better place for it. */
export const showProblem = ({ message }: Error) =>
    toast.add({
        type: "error",
        title: "That did not work",
        description: message,
    });
