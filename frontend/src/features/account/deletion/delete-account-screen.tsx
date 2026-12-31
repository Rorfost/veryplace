"use client";

import Link from "next/link";
import {
    LogOutIcon,
    type LucideIcon,
    RotateCcwIcon,
    Trash2Icon,
    UnlinkIcon,
    UsersIcon,
} from "lucide-react";
import { BackLink } from "@/components/back-link";
import { FreshVisit } from "@/components/fresh-visit";
import { IconBox } from "@/components/icon-box";
import { PageHeading } from "@/components/page-heading";
import { PageSection } from "@/components/page-section";
import { ButtonLink } from "@/components/ui/button-link";
import { useSharedByMe } from "@/features/access/queries";
import { countOf } from "@/lib/count-of";
import { DataDownload } from "../data-download/data-download";
import { EmailAddress, textLink } from "../form-parts";
import { useDeleteAccount } from "../mutations";
import { OwnerProofForm } from "../owner-proof-form";
import { useAccount } from "../session/login-watcher";

/** Says what happens, offers a copy of everything, and only then asks for the password. */
export function DeleteAccountScreen() {
    const { email, hasPassword } = useAccount();

    return (
        <>
            <BackLink href="/settings">Settings</BackLink>
            <PageHeading>Delete your account</PageHeading>

            <div className="mt-8 flex flex-col gap-10 md:gap-12">
                <PageSection
                    title="What happens"
                    help="Nothing is gone before the 30 days are over."
                >
                    <ul className="flex max-w-prose flex-col gap-6">
                        <Step icon={LogOutIcon} title="Your account closes now">
                            You are logged out on all your devices, and you get
                            no more reminders.
                        </Step>
                        <Step icon={UnlinkIcon} title="Your links stop">
                            Nobody else can open what you shared, with a link or
                            with people in a list.
                        </Step>
                        <OthersLoseAccess />
                        <Step
                            icon={RotateCcwIcon}
                            title="You can come back for 30 days"
                        >
                            We send a link to{" "}
                            <EmailAddress>{email}</EmailAddress>. It brings back
                            your account with everything in it.
                        </Step>
                        <Step
                            icon={Trash2Icon}
                            title="Then everything is gone for good"
                        >
                            Nobody can bring it back, also not our team. Other
                            people can take your username.
                        </Step>
                    </ul>
                </PageSection>

                <PageSection
                    title="Keep a copy"
                    help="Download your notes, files and everything else first. What is in the trash is not in it."
                >
                    <FreshVisit>
                        <DataDownload />
                    </FreshVisit>
                </PageSection>

                <PageSection
                    title="Delete it"
                    help={
                        hasPassword
                            ? "Your password shows that it is really you."
                            : "One last check before your account closes."
                    }
                >
                    {/* It never keeps a password for the next visit. */}
                    <FreshVisit>
                        <DeletionForm />
                    </FreshVisit>
                </PageSection>
            </div>
        </>
    );
}

/** Only when other people really use something. They get no message from us, so the user can tell them. */
function OthersLoseAccess() {
    const { data } = useSharedByMe();
    const used =
        data?.items.filter((item) => item.people > 0 && !item.isClosed) ?? [];

    if (!data || used.length === 0) {
        return null;
    }

    const first = used.find((item) => item.name)?.name;
    const things = countOf(used.length, "thing");

    return (
        <Step
            icon={UsersIcon}
            title={`It ends for ${countOf(data.people, "other person", "other people")} too`}
        >
            They lose {things} of yours
            {first && `, such as “${first}”`}. Tell them first, so they can keep
            what they need.{" "}
            <Link href="/shared/by-me" className={textLink}>
                See what you share
            </Link>
        </Step>
    );
}

function DeletionForm() {
    return (
        <OwnerProofForm
            button="Delete my account"
            isDestructive
            send={useDeleteAccount()}
            cancel={
                <ButtonLink href="/settings" variant="outline">
                    Cancel
                </ButtonLink>
            }
        />
    );
}

type StepProps = { icon: LucideIcon; title: string; children: React.ReactNode };

function Step({ icon, title, children }: StepProps) {
    return (
        <li className="flex gap-4">
            <IconBox icon={icon} />
            <div className="min-w-0">
                <h3 className="font-semibold">{title}</h3>
                <p className="text-pretty text-muted-foreground">{children}</p>
            </div>
        </li>
    );
}
