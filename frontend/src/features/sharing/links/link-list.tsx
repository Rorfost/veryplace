import { useState } from "react";
import { cn } from "cn";
import { itemIcons } from "@/components/item-kinds";
import { Leaf, Shelf } from "@/components/leaf";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { Button } from "@/components/ui/button";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { SearchInput } from "@/components/ui/search-input";
import { LoadingIndicator } from "@/components/ui/spinner";
import { countOf } from "@/lib/count-of";
import { withoutScheme } from "@/lib/short-address";
import { useSettled } from "@/lib/use-settled";
import { SharedItemRow } from "../owner/shared-item-row";
import { type LinkFilter, useLinks } from "./queries";

const choices = [
    { value: "all", label: "All" },
    { value: "working", label: "Working" },
    { value: "stopped", label: "Stopped" },
] as const;

const WAIT_AFTER_LAST_LETTER = 300;

/** Every link of the user, with a search. */
export function LinkList() {
    const [typed, setTyped] = useState("");
    const [show, setShow] = useState<LinkFilter["show"]>("all");

    const search = useSettled(typed.trim(), WAIT_AFTER_LAST_LETTER);
    const links = useLinks({ search, show });
    const isFiltered = search !== "" || show !== "all";

    function showAll() {
        setTyped("");
        setShow("all");
    }

    if (links.isPending) {
        return <LoadingIndicator>Loading your links…</LoadingIndicator>;
    }

    const items = links.data?.pages.flatMap((page) => page.items) ?? [];

    if (items.length === 0 && links.isSuccess && !isFiltered && !typed) {
        return <NoLinksYet />;
    }

    return (
        <div className="flex flex-col gap-4">
            <div className="flex flex-col gap-3 @xl:flex-row">
                <div className="flex-1">
                    <SearchInput
                        label="Search your links"
                        placeholder="Search"
                        value={typed}
                        onChange={({ target }) => setTyped(target.value)}
                    />
                </div>
                <ChoiceGroup
                    aria-label="Which links"
                    options={choices}
                    value={show}
                    onValueChange={setShow}
                    className="grid grid-cols-3"
                />
            </div>

            {links.isLoadingError ? (
                <LoadingProblem
                    title="We could not load your links"
                    message={links.error.message}
                    loading={links.isFetching}
                    onTryAgain={() => links.refetch()}
                />
            ) : items.length === 0 ? (
                <div className="flex flex-col items-start gap-4 py-4">
                    <p role="status">No link fits your search.</p>
                    <Button variant="outline" onClick={showAll}>
                        Show all links
                    </Button>
                </div>
            ) : (
                <>
                    <ul
                        aria-busy={links.isPlaceholderData}
                        className={cn(
                            "transition-opacity duration-150 motion-reduce:transition-none",
                            links.isPlaceholderData && "opacity-60",
                        )}
                    >
                        {items.map((link) => (
                            <SharedItemRow
                                key={link.id}
                                icon={itemIcons.link}
                                item={link}
                                href={`/links/${link.id}`}
                                title={withoutScheme(link.shortUrl)}
                                details={withoutScheme(link.targetUrl)}
                                url={link.shortUrl}
                                now={links.dataUpdatedAt}
                            />
                        ))}
                    </ul>

                    <ListEnd
                        query={links}
                        shown={`${countOf(items.length, "link")} shown`}
                        problem="We could not load the older links"
                    >
                        {!links.hasNextPage &&
                            links.data?.pages.length !== 1 &&
                            "That is everything."}
                    </ListEnd>
                </>
            )}
        </div>
    );
}

function NoLinksYet() {
    return (
        <div className="max-w-md">
            <Shelf>
                <Leaf position="low" />
            </Shelf>
            <p className="mt-5 text-lg text-pretty text-muted-foreground">
                Your short links will stand here, and you will see how often
                people open them.
            </p>
        </div>
    );
}
