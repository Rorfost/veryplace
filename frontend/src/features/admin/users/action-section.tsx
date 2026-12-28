import { useRouter } from "next/navigation";
import { PageSection } from "@/components/page-section";
import { useAccount } from "@/features/account/session/login-watcher";
import { ActionButton } from "./action-button";
import type { UserAction, UserDetails } from "./queries";
import { useDoneMessage } from "./use-done-message";

/** These two are next to the devices. */
const isAboutDevices = (action: UserAction) =>
    action === "LOG_OUT_DEVICE" || action === "LOG_OUT_EVERYWHERE";

/** What the admin can do with this account now. */
export function ActionSection({ details }: { details: UserDetails }) {
    const router = useRouter();
    const { heading, showDone } = useDoneMessage();
    const isMe = useAccount().id === details.account.user.id;

    const actions = details.possibleActions.filter(
        (action) => !isAboutDevices(action),
    );

    return (
        <PageSection
            title="Actions"
            help="Every action is saved in the history, with your note."
            headingRef={heading}
        >
            {actions.length > 0 ? (
                <div className="flex flex-wrap gap-3">
                    {actions.map((action) => (
                        <ActionButton
                            key={action}
                            action={action}
                            details={details}
                            onDone={(title) => {
                                showDone(title);

                                if (action === "DELETE_FOR_GOOD") {
                                    router.replace("/admin/users");
                                }
                            }}
                        />
                    ))}
                </div>
            ) : (
                <p className="max-w-prose text-pretty">
                    {isMe
                        ? "This is your own account. You can change it in your settings, but not here."
                        : "The 30 days are over, so nobody can restore this account. We remove it soon."}
                </p>
            )}
        </PageSection>
    );
}
