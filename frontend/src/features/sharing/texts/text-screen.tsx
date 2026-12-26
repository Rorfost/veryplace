"use client";

import { useRouter } from "next/navigation";
import { BackLink } from "@/components/back-link";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { CopyButton } from "@/components/ui/copy-button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { withIds } from "@/lib/api-path";
import { withoutScheme } from "@/lib/short-address";
import { OpensSection } from "../analytics/opens-section";
import { ItemNotice } from "../owner/item-notice";
import { ItemProblem } from "../owner/item-problem";
import { StopSection } from "../owner/stop-section";
import { EditTextForm } from "./edit-text-form";
import { useDeleteText, useUpdateText } from "./mutations";
import { type SharedText, textKey, useText } from "./queries";
import { TextQrCode } from "./text-qr-code";

/** Everything about one text that the user shares. */
export function TextScreen({ textId }: { textId: string }) {
    const text = useText(textId);

    return (
        <>
            <BackLink href="/texts">Texts</BackLink>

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
            <div className="flex max-w-3xl flex-col gap-5">
                <div className="flex flex-col gap-2">
                    <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                        {text.title ?? "Text without a title"}
                    </MainHeading>

                    <p className="text-lg wrap-anywhere text-muted-foreground">
                        {withoutScheme(text.url)}
                    </p>
                </div>

                <ItemNotice item={text} kind="text" />

                {!isBlocked && (
                    <div className="flex flex-wrap gap-3">
                        <CopyButton text={text.url} label="Copy link" />
                        <TextQrCode text={text} />
                    </div>
                )}
            </div>

            <OpensSection
                kind="text"
                item={text}
                itemKey={textKey(text.id)}
                path={withIds("/texts/{textId}/analytics", { textId: text.id })}
            />

            {!isBlocked && (
                <>
                    <PageSection
                        title="Text and options"
                        help="Change the text and who can open it. The link stays the same."
                    >
                        <EditTextForm text={text} />
                    </PageSection>

                    <StopSection
                        kind="text"
                        isTurnedOff={text.status === "TURNED_OFF"}
                        turnOff={(turnedOff) =>
                            update.mutateAsync({ turnedOff })
                        }
                        deleteItem={deleteText}
                    />
                </>
            )}
        </div>
    );
}
