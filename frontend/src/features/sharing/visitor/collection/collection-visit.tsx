import type { UseQueryResult } from "@tanstack/react-query";
import { TimerIcon } from "lucide-react";
import { Message } from "@/components/message";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { LoadingIndicator } from "@/components/ui/spinner";
import type { ApiError } from "@/lib/api-client";
import type { SharedLink } from "../../shared-link";
import { ClosedItem, isClosed } from "../closed-item";
import { AddPage } from "../collecting/add-page";
import { useCollectingPage } from "../collecting/queries";
import { OpenedCollection } from "./opened-collection";
import { useSharedCollection } from "./queries";
import { SurpriseOpening } from "./surprise-opening";
import { forgetVisit, useVisit } from "./visit";

type CollectionVisitProps = {
    link: SharedLink;
    /** True for a link that only collects things. */
    collects: boolean;
    /** The visitor wants to open it again, after a long time. */
    onOpenAgain: () => void;
    /** Before the collection opens. */
    children: React.ReactNode;
};

/** A shared collection. It opens one time, and then stays open in this tab, also after a reload. */
export function CollectionVisit({
    link,
    collects,
    onOpenAgain,
    children,
}: CollectionVisitProps) {
    const visitKey = useVisit(link);

    if (visitKey === undefined) {
        return <LoadingIndicator>Opening the collection…</LoadingIndicator>;
    }

    if (visitKey === null) {
        return children;
    }

    const Visit = collects ? AddingVisit : ReadingVisit;

    return (
        <Visit
            key={visitKey}
            link={link}
            visitKey={visitKey}
            onOpenAgain={onOpenAgain}
        />
    );
}

type VisitProps = Pick<CollectionVisitProps, "link" | "onOpenAgain"> & {
    visitKey: string;
};

function ReadingVisit({ link, visitKey, onOpenAgain }: VisitProps) {
    return (
        <VisitFrame
            link={link}
            onOpenAgain={onOpenAgain}
            visit={useSharedCollection(visitKey)}
        >
            {(collection) => (
                <SurpriseOpening visitKey={visitKey}>
                    <OpenedCollection
                        link={link}
                        visitKey={visitKey}
                        collection={collection}
                    />
                </SurpriseOpening>
            )}
        </VisitFrame>
    );
}

function AddingVisit({ link, visitKey, onOpenAgain }: VisitProps) {
    return (
        <VisitFrame
            link={link}
            onOpenAgain={onOpenAgain}
            visit={useCollectingPage(visitKey)}
        >
            {(page) => <AddPage visitKey={visitKey} page={page} />}
        </VisitFrame>
    );
}

type VisitFrameProps<Data> = Pick<VisitProps, "link" | "onOpenAgain"> & {
    visit: UseQueryResult<Data, ApiError>;
    children: (data: Data) => React.ReactNode;
};

/** Everything that can happen before or in place of the page. */
function VisitFrame<Data>({
    link,
    onOpenAgain,
    visit: { data, error, refetch, isFetching },
    children,
}: VisitFrameProps<Data>) {
    if (error?.code === "VISIT_ENDED") {
        return (
            <Message
                icon={TimerIcon}
                title="Open this collection again"
                text="You opened it some time ago, so this page has closed."
                takesFocus={data !== undefined}
            >
                <Button
                    size="lg"
                    onClick={() => {
                        forgetVisit(link);
                        onOpenAgain();
                    }}
                >
                    Open collection
                </Button>
            </Message>
        );
    }

    // The owner can turn off the link while this page is open.
    if (error && isClosed(error.code)) {
        return (
            <ClosedItem problem={error.code} takesFocus={data !== undefined} />
        );
    }

    if (data) {
        return children(data);
    }

    if (error) {
        return (
            <div className="my-auto flex w-full max-w-160 flex-col items-start gap-4">
                <Alert variant="error" className="w-full">
                    {error.message}
                </Alert>
                <Button loading={isFetching} onClick={() => void refetch()}>
                    Try again
                </Button>
            </div>
        );
    }

    return <LoadingIndicator>Opening the collection…</LoadingIndicator>;
}
