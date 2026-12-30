import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm } from "react-hook-form";
import { z } from "zod";
import { InboxIcon } from "lucide-react";
import { MoreDetails } from "@/components/more-details";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Button } from "@/components/ui/button";
import { CopyButton } from "@/components/ui/copy-button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { BoxPart } from "@/features/sharing/box/share-box";
import { EndField } from "@/features/sharing/options/share-options";
import {
    shareOptionsShape,
    toChangedRules,
    toShareOptions,
} from "@/features/sharing/options/share-options-values";
import { QrCodeButton } from "@/features/sharing/qr-code/qr-code-button";
import type { ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { showServerError } from "@/lib/form-errors";
import { toLongDate } from "@/lib/long-date";
import { withoutScheme } from "@/lib/short-address";
import { type Collecting, useChangeCollecting, useCollecting } from "./queries";

const MOST_THINGS = 50;

/** One more choice in the share box: people do not look at the collection, they put something in. */
export function CollectPart({ collectionId }: { collectionId: string }) {
    const { data } = useCollecting(collectionId);
    const { start } = useChangeCollecting(collectionId);

    if (!data) {
        return null;
    }

    return (
        <BoxPart title="Collect from others">
            <p className="text-pretty text-muted-foreground">
                With a second link, people can add notes, websites and files,
                also without an account. Everything waits until you keep it, and
                it uses your space.
            </p>

            <div className="mt-4">
                {data.link && data.link.share.status !== "TURNED_OFF" ? (
                    <CollectLink
                        collectionId={collectionId}
                        collecting={data}
                        link={data.link}
                    />
                ) : (
                    <Button
                        variant="outline"
                        loading={start.isPending}
                        onClick={() =>
                            start.mutate(rulesOf(data), {
                                onError: showProblem,
                            })
                        }
                    >
                        <InboxIcon aria-hidden="true" />
                        {data.link ? "Collect again" : "Start collecting"}
                    </Button>
                )}
            </div>
        </BoxPart>
    );
}

export const rulesOf = ({
    needsLogin,
    showsThings,
    maxThings,
}: Collecting) => ({
    needsLogin,
    showsThings,
    maxThings,
});

type CollectLinkProps = {
    collectionId: string;
    collecting: Collecting;
    link: NonNullable<Collecting["link"]>;
};

function CollectLink({ collectionId, collecting, link }: CollectLinkProps) {
    const { stop } = useChangeCollecting(collectionId);
    const { share } = link;

    if (share.status === "BLOCKED") {
        return (
            <p className="text-muted-foreground">
                VeryPlace blocked this link, so nobody can add something.
            </p>
        );
    }

    return (
        <div className="flex flex-col gap-4">
            <div>
                <p className="font-semibold wrap-anywhere">
                    {withoutScheme(share.url)}
                </p>
                <p className="text-sm text-muted-foreground">
                    {share.status === "EXPIRED"
                        ? "It has ended. Choose a new day below, and people can add things again."
                        : share.expiresAt
                          ? `Works until ${toLongDate(share.expiresAt)}`
                          : "Works until you stop it"}
                </p>
            </div>

            <div className="flex flex-wrap gap-3">
                <CopyButton text={share.url} label="Copy link to add" />
                <QrCodeButton
                    path={withIds(
                        "/thing-links/{kind}/{itemId}/{linkId}/qr-code",
                        {
                            kind: "COLLECTION",
                            itemId: collectionId,
                            linkId: link.id,
                        },
                    )}
                    url={share.url}
                    title="QR code to add something"
                />
                <Button
                    variant="outline"
                    loading={stop.isPending}
                    onClick={() =>
                        stop.mutate(undefined, { onError: showProblem })
                    }
                >
                    Stop collecting
                </Button>
            </div>

            <MoreDetails
                title="Who can add, and how much"
                isOpen={share.status === "EXPIRED"}
            >
                <div className="pt-3">
                    <RulesForm
                        collectionId={collectionId}
                        collecting={collecting}
                        link={link}
                    />
                </div>
            </MoreDetails>
        </div>
    );
}

const schema = z.object({
    needsLogin: z.boolean(),
    showsThings: z.boolean(),
    maxThings: z
        .string()
        .trim()
        .refine(
            (typed) =>
                /^\d+$/.test(typed) &&
                Number(typed) >= 1 &&
                Number(typed) <= MOST_THINGS,
            `Enter a number between 1 and ${MOST_THINGS}.`,
        ),
    end: shareOptionsShape.end,
});

function RulesForm({ collectionId, collecting, link }: CollectLinkProps) {
    const { start } = useChangeCollecting(collectionId);
    const saved = toShareOptions(link.share);
    const form = useForm<z.infer<typeof schema>>({
        resolver: zodResolver(schema),
        defaultValues: {
            ...rulesOf(collecting),
            maxThings: String(collecting.maxThings),
            end: saved.end,
        },
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async ({ end, maxThings, ...rules }) => {
        const { expiresAt } = toChangedRules({ ...saved, end }, link.share);

        try {
            await start.mutateAsync({
                ...rules,
                maxThings: Number(maxThings),
                // Undefined says that the user did not touch it, and null that there is no end.
                expiresAt:
                    (expiresAt === undefined
                        ? link.share.expiresAt
                        : expiresAt) ?? undefined,
            });
            form.reset(form.getValues());
            toast.add({ type: "success", title: "Saved" });
        } catch (error) {
            showServerError(form, error as ApiError, {
                INVALID_END_DATE: "end.date",
            });
        }
    });

    return (
        <Form form={form} onSubmit={submit} className="gap-5">
            <FormError>{errors.root?.server?.message}</FormError>

            <Controller
                control={form.control}
                name="needsLogin"
                render={({ field }) => (
                    <SwitchRow
                        title="Only with an account"
                        text="Then you always know who added something. Without it, people write their name themselves."
                        isOn={field.value}
                        onChange={field.onChange}
                    />
                )}
            />
            <Controller
                control={form.control}
                name="showsThings"
                render={({ field }) => (
                    <SwitchRow
                        title="Show what is already there"
                        text="People see the names of the things in this collection, so nobody adds the same thing again. They never see what waits."
                        isOn={field.value}
                        onChange={field.onChange}
                    />
                )}
            />

            <Field invalid={errors.maxThings !== undefined}>
                <FieldLabel>Things for each person</FieldLabel>
                <Input
                    inputMode="numeric"
                    autoComplete="off"
                    className="max-w-40"
                    {...form.register("maxThings")}
                />
                <FieldError>{errors.maxThings?.message}</FieldError>
                <FieldDescription>Up to {MOST_THINGS}.</FieldDescription>
            </Field>

            <EndField canBeForever isSaved />

            <Button type="submit" loading={isSubmitting} className="self-start">
                Save
            </Button>
        </Form>
    );
}
