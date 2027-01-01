import Link from "next/link";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { countOf } from "@/lib/count-of";
import { type Publication, usePublication, usePublish } from "./queries";

/** In the share window of a collection: puts it on the page "Discover". */
export function PublishSwitch({ collectionId }: { collectionId: string }) {
    const publication = usePublication(collectionId).data;
    const publish = usePublish(collectionId);

    if (!publication) {
        return null;
    }

    const { isPublished, missing } = publication;
    const isOn = publish.isPending ? publish.variables : isPublished;

    return (
        <div>
            <SwitchRow
                title="Public on Discover"
                text={describe(publication)}
                isOn={isOn}
                isDisabled={missing.length > 0 && !isPublished}
                onChange={(isOn) =>
                    publish.mutate(isOn, { onError: showProblem })
                }
            />

            {missing.includes("PROFILE") && (
                <Link
                    href="/profile"
                    className="inline-flex min-h-control items-center rounded-sm font-medium text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                >
                    Make your profile public
                </Link>
            )}
        </div>
    );
}

function describe({ isPublished, missing, thanks, saves }: Publication) {
    if (missing.length > 0) {
        const reason = missing.includes("PROFILE")
            ? "a public profile"
            : "a link without a password, an end date or a limit, where visitors only look";

        return isPublished
            ? `Hidden now. It needs ${reason}.`
            : `Everybody can find it there. It needs ${reason}.`;
    }

    return isPublished
        ? `Everybody finds it there and on your profile. So far: ${countOf(thanks, "thank you", "thank yous")} and ${countOf(saves, "saved copy", "saved copies")}.`
        : "Everybody can find it there and on your profile.";
}
