import { useRef, useState } from "react";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { toLongDate } from "@/lib/long-date";
import { FreshVisit } from "@/components/fresh-visit";
import { useCancelEmailChange, useChangeEmail } from "../mutations";
import { useEmailChange } from "../queries";
import { useAccount } from "../session/login-watcher";
import { ChangeEmailForm } from "./change-email-form";
import { SettingsSection } from "./settings-section";

export function EmailSection() {
    const { email, hasPassword } = useAccount();
    const heading = useRef<HTMLHeadingElement>(null);

    return (
        <SettingsSection
            title="Email"
            help="You log in with it, and we send you important messages there."
            headingRef={heading}
        >
            <p className="mb-5 text-lg font-semibold wrap-anywhere">{email}</p>

            {hasPassword ? (
                <FreshVisit>
                    <ChangeEmail
                        // The button that was pressed is gone, so the focus needs a new place.
                        onGone={() => heading.current?.focus()}
                    />
                </FreshVisit>
            ) : (
                <p className="max-w-prose text-pretty">
                    To change it, first choose a password below. Google still
                    works after that.
                </p>
            )}
        </SettingsSection>
    );
}

/**
 * Until we know more, it looks as if a change is possible, because this is almost always true. The
 * backend checks it again.
 */
function ChangeEmail({ onGone }: { onGone: () => void }) {
    const { newEmail, nextChangeAt } = useEmailChange().data ?? {};
    const change = useChangeEmail();
    const cancel = useCancelEmailChange();

    const [form, setForm] = useState<"not opened" | "open" | "closed">(
        "not opened",
    );

    function closeAfterSending() {
        setForm("not opened");
        onGone();
    }

    function cancelChange() {
        cancel.mutate(undefined, {
            onSuccess: () => {
                toast.add({ type: "success", title: "Change canceled" });
                onGone();
            },
            onError: (error) =>
                toast.add({
                    type: "error",
                    title: "The change is not canceled",
                    description: error.message,
                }),
        });
    }

    if (nextChangeAt) {
        return (
            <p className="max-w-prose text-pretty">
                You changed your email a short time ago. You can change it again
                after {toLongDate(nextChangeAt)}.
            </p>
        );
    }

    if (newEmail) {
        return (
            <div className="flex max-w-xl flex-col items-start gap-5">
                <Alert variant="info">
                    <AlertTitle className="wrap-anywhere">
                        Waiting for {newEmail}
                    </AlertTitle>
                    <AlertDescription>
                        We sent a link there. Open it within 24 hours on a
                        device where you are logged in. Until then, your old
                        email still works.
                    </AlertDescription>
                </Alert>

                <p className="text-pretty text-muted-foreground">
                    No message there? Look in the spam folder, or cancel the
                    change and try again.
                </p>

                <Button
                    variant="outline"
                    loading={cancel.isPending}
                    onClick={cancelChange}
                >
                    Cancel change
                </Button>
            </div>
        );
    }

    if (form === "open") {
        return (
            <ChangeEmailForm
                change={change}
                onSent={closeAfterSending}
                onCancel={() => setForm("closed")}
            />
        );
    }

    return (
        <Button
            variant="outline"
            // The form had the focus, so the button gets it back.
            autoFocus={form === "closed"}
            onClick={() => setForm("open")}
        >
            Change email
        </Button>
    );
}
