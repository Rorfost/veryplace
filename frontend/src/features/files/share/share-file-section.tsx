import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { PageSection } from "@/components/page-section";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { useAccount } from "@/features/account/session/login-watcher";
import { HiddenShareOptions } from "@/features/sharing/options/share-options";
import {
    noShareOptions,
    shareOptionErrors,
    type ShareOptionsValues,
    toNewRules,
} from "@/features/sharing/options/share-options-values";
import { showServerError } from "@/lib/form-errors";
import { useShareFile } from "./mutations";
import { shareSchema } from "./schemas";

type ShareFileSectionProps = {
    fileId: string;
    /** After the user deleted the link. */
    takesFocus: boolean;
    onShare: () => void;
};

/** Makes the link to a private file. */
export function ShareFileSection({
    fileId,
    takesFocus,
    onShare,
}: ShareFileSectionProps) {
    return (
        <PageSection
            title="Share"
            help="Only you can open this file. With a link, other people can download it too, without an account."
            headingRef={takesFocus ? focusOn : undefined}
        >
            <ShareFileForm fileId={fileId} onShare={onShare} />
        </PageSection>
    );
}

/** Outside of the component, so it runs one time and not after each change on the page. */
const focusOn = (heading: HTMLElement | null) => heading?.focus();

function ShareFileForm({
    fileId,
    onShare,
}: Pick<ShareFileSectionProps, "fileId" | "onShare">) {
    const { username } = useAccount();
    const share = useShareFile(fileId);

    const form = useForm<ShareOptionsValues>({
        resolver: zodResolver(shareSchema),
        defaultValues: noShareOptions,
    });

    const submit = form.handleSubmit((values) => {
        onShare();
        share.mutate(toNewRules(values), {
            onError: (error) => showServerError(form, error, shareOptionErrors),
        });
    });

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{form.formState.errors.root?.server?.message}</FormError>

            <HiddenShareOptions
                kind="file"
                username={username ?? undefined}
                isStacked
            >
                <Button type="submit" loading={share.isPending}>
                    Create link
                </Button>
            </HiddenShareOptions>
        </Form>
    );
}
