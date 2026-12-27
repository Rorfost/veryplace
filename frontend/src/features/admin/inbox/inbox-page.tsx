import type { UseQueryResult } from "@tanstack/react-query";
import { InboxIcon } from "lucide-react";
import { BackLink } from "@/components/back-link";
import { LoadingProblem } from "@/components/loading-problem";
import { Message } from "@/components/message";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import type { ApiError } from "@/lib/api-client";

type InboxPageProps<Item> = {
    query: UseQueryResult<Item, ApiError>;
    /** Such as "report". */
    thing: string;
    /** The list that the page belongs to. */
    list: { address: string; name: string };
    /** "now" is when the page arrived, in milliseconds. */
    children: (item: Item, now: number) => React.ReactNode;
};

/** The page of one thing that people sent us, with every state of loading. */
export function InboxPage<Item>({
    query,
    thing,
    list,
    children,
}: InboxPageProps<Item>) {
    return (
        <>
            <BackLink href={list.address}>{list.name}</BackLink>

            {query.isPending && (
                <LoadingIndicator>Loading the {thing}…</LoadingIndicator>
            )}

            {query.isLoadingError && (
                <Problem query={query} thing={thing} list={list} />
            )}

            {query.data !== undefined &&
                children(query.data, query.dataUpdatedAt)}
        </>
    );
}

function Problem({
    query: { error, isFetching, refetch },
    thing,
    list,
}: Omit<InboxPageProps<unknown>, "children">) {
    // An address that somebody typed wrong has an ID that the backend cannot read.
    const doesNotExist = error?.status === 404 || error?.status === 400;

    if (doesNotExist) {
        return (
            <Message
                icon={InboxIcon}
                isBroken
                title={`This ${thing} is not here`}
                text={`We delete a ${thing} one year after it arrived. Maybe the address is wrong too.`}
            >
                <ButtonLink href={list.address} size="lg">
                    Back to the list
                </ButtonLink>
            </Message>
        );
    }

    return (
        <LoadingProblem
            title={`We could not load the ${thing}`}
            message={error?.message ?? ""}
            loading={isFetching}
            onTryAgain={() => refetch()}
        />
    );
}
