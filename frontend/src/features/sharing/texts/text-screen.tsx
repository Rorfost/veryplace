"use client";

import { useRouter } from "next/navigation";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ThingCollections } from "@/features/collections/add-to-collection-button";
import { BackToList } from "@/features/collections/back-to-collection";
import { toast } from "@/components/ui/toast";
import { ProfileSwitch } from "@/features/public-profile/profile-switch";
import { withIds } from "@/lib/api-path";
import { OpensSection } from "../analytics/opens-section";
import { ShareBox } from "../box/share-box";
import { DeleteSection } from "../owner/delete-section";
import { ItemProblem } from "../owner/item-problem";
import { EditTextForm } from "./edit-text-form";
import { useDeleteText, useUpdateText } from "./mutations";
import { type SharedText, textKey, useText } from "./queries";

/** Everything about one text that the user shares. */
export function TextScreen({ textId }: { textId: string }) {
    const text = useText(textId);

    return (
        <>
            <BackToList href="/texts">Texts</BackToList>

            {text.isPending && (
                <LoadingIndicator>Loading your text…</LoadingIndicator>
            )}

            {text.isLoadingError && (
                <ItemProblem
                    kind="text"
                    error={text.error}
                    loading={text.isFetching}
                    onTryAgain={() => text.refetch()}
                    listHref="/texts"
                />
            )}

            {text.data && <TextDetails text={text.data} />}
        </>
    );
}

function TextDetails({ text }: { text: SharedText }) {
    const router = useRouter();
    const update = useUpdateText(text.id);
    const remove = useDeleteText(text.id);
    const isBlocked = text.status === "BLOCKED";

    async function deleteText() {
        await remove.mutateAsync();

        toast.add({ type: "success", title: "Text deleted" });
        router.replace("/texts");
    }

    return (
        <div className="flex flex-col gap-10">
            <div className="flex max-w-3xl flex-col gap-2">
                <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                    {text.title ?? "Text without a title"}
                </MainHeading>
                {!isBlocked && (
                    <ThingCollections
                        thing={{ kind: "TEXT", id: text.id }}
                        className="-ml-2.5 self-start"
                    />
                )}
            </div>

            <PageSection title="Share" help="Who can read this text, and how.">
                <ShareBox
                    kind="text"
                    share={text}
                    actions={{ change: update.mutateAsync }}
                    qrCodePath={withIds("/texts/{textId}/qr-code", {
                        textId: text.id,
                    })}
                    forEverybody={
                        <ProfileSwitch
                            kind="TEXT"
                            thingId={text.id}
                            share={text}
                        />
                    }
                />
            </PageSection>

            <OpensSection
                kind="text"
                item={text}
                itemKey={textKey(text.id)}
                path={withIds("/texts/{textId}/analytics", { textId: text.id })}
            />

            {!isBlocked && (
                <>
                    <PageSection
                        title="Text"
                        help="Change the text. The link stays the same."
                    >
                        <EditTextForm text={text} />
                    </PageSection>

                    <DeleteSection kind="text" deleteItem={deleteText} />
                </>
            )}
        </div>
    );
}
