import { InboxIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { ButtonLink } from "@/components/ui/button-link";
import { countOf } from "@/lib/count-of";
import type { Collection } from "../queries";

/** What other people sent, above the things. Only the owner gets it. */
export function WaitingNotice({ collection }: { collection: Collection }) {
    const { id, waiting } = collection;

    if (waiting === 0) {
        return null;
    }

    return (
        <section
            aria-label="Waiting for you"
            className="mt-6 flex flex-wrap items-center gap-x-4 gap-y-3 rounded-xl bg-soft p-4 text-soft-foreground"
        >
            <IconBox icon={InboxIcon} tone="strong" />
            <p className="min-w-0 flex-[1_1_12rem] text-pretty">
                <span className="block font-semibold">
                    {countOf(waiting, "thing")}{" "}
                    {waiting === 1 ? "waits" : "wait"} for you
                </span>
                Other people sent {waiting === 1 ? "it" : "them"}. Only you can
                see {waiting === 1 ? "it" : "them"} until you decide.
            </p>
            <ButtonLink href={`/collections/${id}/waiting`}>
                Look and decide
            </ButtonLink>
        </section>
    );
}
