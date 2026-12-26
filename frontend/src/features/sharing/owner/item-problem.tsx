import { UnlinkIcon } from "lucide-react";
import { LoadingProblem } from "@/components/loading-problem";
import { Message } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";
import type { ApiError } from "@/lib/api-client";

type ItemProblemProps = {
    /** Such as "link". */
    kind: string;
    error: ApiError;
    loading: boolean;
    onTryAgain: () => void;
    /** The list, such as "/links". */
    listHref: string;
};

/** In place of the page of a link or a text that did not load. */
export function ItemProblem({
    kind,
    error,
    loading,
    onTryAgain,
    listHref,
}: ItemProblemProps) {
    // An address that somebody typed wrong has an ID that the backend cannot read.
    const doesNotExist = error.status === 404 || error.status === 400;

    if (doesNotExist) {
        return (
            <Message
                icon={UnlinkIcon}
                isBroken
                title={`This ${kind} does not exist`}
                text="Maybe you deleted it, or it belongs to another account."
            >
                <ButtonLink href={listHref} size="lg">
                    Show my {kind}s
                </ButtonLink>
            </Message>
        );
    }

    return (
        <LoadingProblem
            title={`We could not load this ${kind}`}
            message={error.message}
            loading={loading}
            onTryAgain={onTryAgain}
        />
    );
}
