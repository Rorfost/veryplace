"use client";

import { itemIcons } from "@/components/item-kinds";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { SeveralToCollection } from "@/features/collections/existing-things-dialog";
import { countOf } from "@/lib/count-of";
import { withoutScheme } from "@/lib/short-address";
import { NoItemsYet } from "../owner/no-items-yet";
import { SharedItemRow } from "../owner/shared-item-row";
import { type TextPreview, useTexts } from "./queries";

/** Every text that the user shares. */
export function TextsScreen() {
    const texts = useTexts();
    const items = texts.data?.pages.flatMap((page) => page.items) ?? [];

    return (
        <>
            <div className="flex max-w-3xl flex-wrap items-center justify-between gap-4">
                <PageHeading>Texts</PageHeading>
                {items.length > 0 && <NewTextButton />}
            </div>

            <div className="mt-6 max-w-3xl">
                {texts.isPending ? (
                    <LoadingIndicator>Loading your texts…</LoadingIndicator>
                ) : texts.isLoadingError ? (
                    <LoadingProblem
                        title="We could not load your texts"
                        message={texts.error.message}
                        loading={texts.isFetching}
                        onTryAgain={() => texts.refetch()}
                    />
                ) : items.length === 0 ? (
                    <NoItemsYet
                        text="Share a long message, a list or some code with one short link. Your texts will stand here."
                        action={<NewTextButton />}
                    />
                ) : (
                    <>
                        <SeveralToCollection kind="TEXT" />
                        <ul>
                            {items.map((text) => (
                                <SharedItemRow
                                    key={text.id}
                                    icon={itemIcons.text}
                                    item={text}
                                    href={`/texts/${text.id}`}
                                    title={text.title ?? firstLineOf(text)}
                                    details={withoutScheme(text.url)}
                                    url={text.url}
                                    now={texts.dataUpdatedAt}
                                />
                            ))}
                        </ul>

                        <ListEnd
                            className="mt-4"
                            query={texts}
                            shown={`${countOf(items.length, "text")} shown`}
                            problem="We could not load the older texts"
                        >
                            {!texts.hasNextPage &&
                                texts.data?.pages.length !== 1 &&
                                "That is everything."}
                        </ListEnd>
                    </>
                )}
            </div>
        </>
    );
}

function NewTextButton() {
    return <ButtonLink href="/texts/new">New text</ButtonLink>;
}

function firstLineOf({ preview }: TextPreview) {
    // The first 200 characters can all be empty lines.
    return preview.trim().split("\n")[0] || "Text without a title";
}
