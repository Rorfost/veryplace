import { useId, useState } from "react";
import { useRouter } from "next/navigation";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { useAccount } from "@/features/account/session/login-watcher";
import {
    collectionSchema,
    MAX_NAME,
} from "@/features/collections/collection-schema";
import {
    type CollectionValues,
    useCreateCollection,
} from "@/features/collections/mutations";
import { useCollections } from "@/features/collections/queries";
import { showServerError } from "@/lib/form-errors";
import { withStorage } from "@/lib/storage";
import type { Dashboard } from "./queries";

type FirstCollectionProps = { dashboard: Dashboard; className?: string };

/** The first step of somebody new. It goes away when the user has anything, or skips it. */
export function FirstCollection({
    dashboard,
    className,
}: FirstCollectionProps) {
    const skipped = `veryplace-first-step-skipped:${useAccount().id}`;
    const collections = useCollections();
    const [isSkipped, setIsSkipped] = useState(
        () => withStorage((storage) => storage.getItem(skipped)) === "yes",
    );

    const isNew =
        collections.data?.length === 0 &&
        Object.values(dashboard).every((items) => items.length === 0);

    if (!isNew || isSkipped) {
        return null;
    }

    function skip() {
        withStorage((storage) => storage.setItem(skipped, "yes"));
        setIsSkipped(true);
    }

    return (
        <div className={className}>
            <FirstCollectionForm onSkip={skip} />
        </div>
    );
}

function FirstCollectionForm({ onSkip }: { onSkip: () => void }) {
    const router = useRouter();
    const create = useCreateCollection();
    const titleId = useId();

    const form = useForm<CollectionValues>({
        resolver: zodResolver(collectionSchema),
        defaultValues: { name: "", description: "" },
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async (values) => {
        try {
            const { id } = await create.mutateAsync(values);
            router.push(`/collections/${id}`);
        } catch (error) {
            showServerError(form, error as never, {
                COLLECTION_NAME_TAKEN: "name",
            });
        }
    });

    return (
        <section
            aria-labelledby={titleId}
            className="max-w-5xl rounded-xl border bg-card p-5 motion-safe:animate-appear sm:p-6"
        >
            <h2
                id={titleId}
                className="font-display text-xl font-bold tracking-tight"
            >
                What do you want to put together?
            </h2>
            <p className="mt-1.5 max-w-prose text-pretty text-muted-foreground">
                Your work, a course, a project with others. Notes, files,
                websites and tasks about it then stand in one place, and you can
                share all of them with one link.
            </p>

            <Form form={form} onSubmit={submit} className="mt-5">
                <FormError>{errors.root?.server?.message}</FormError>

                <Field invalid={errors.name !== undefined}>
                    <FieldLabel>Name</FieldLabel>
                    <Input
                        dir="auto"
                        autoComplete="off"
                        placeholder="Photo course"
                        maxLength={MAX_NAME}
                        {...form.register("name")}
                    />
                    <FieldError>{errors.name?.message}</FieldError>
                </Field>

                <div className="flex flex-wrap gap-3">
                    <Button type="submit" loading={isSubmitting}>
                        Create collection
                    </Button>
                    <ButtonLink href="/collections" variant="outline">
                        See examples
                    </ButtonLink>
                    <Button type="button" variant="ghost" onClick={onSkip}>
                        Skip
                    </Button>
                </div>
            </Form>
        </section>
    );
}
