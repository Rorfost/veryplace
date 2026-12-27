"use client";

import { ExternalLinkIcon } from "lucide-react";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { PageSection } from "@/components/page-section";
import { ButtonLink } from "@/components/ui/button-link";
import { buttonVariants } from "@/components/ui/button-variants";
import { Meter } from "@/components/ui/meter";
import { LoadingIndicator } from "@/components/ui/spinner";
import { fileSize } from "@/lib/file-size";
import { type Figure, Figures } from "./figures";
import { type Overview, useOverview } from "./queries";
import { SharedKinds } from "./shared-kinds";

/** The start page of the admin area: how the whole app is doing, only with numbers. */
export function OverviewScreen() {
    const { data, dataUpdatedAt, error, isFetching, refetch } = useOverview();

    return (
        <>
            <PageHeading>Overview</PageHeading>

            {data ? (
                <>
                    <p className="mt-2 text-muted-foreground tabular-nums">
                        Everything together, at{" "}
                        {new Date(dataUpdatedAt).toLocaleTimeString("en-GB", {
                            timeStyle: "short",
                        })}
                        . “New” means the last 7 days.
                    </p>

                    <div className="mt-10 flex flex-col gap-10">
                        <Numbers overview={data} />
                    </div>
                </>
            ) : (
                <div className="mt-8">
                    {error ? (
                        <LoadingProblem
                            title="We could not load the numbers"
                            message={error.message}
                            loading={isFetching}
                            onTryAgain={() => refetch()}
                        />
                    ) : (
                        <LoadingIndicator>
                            Loading the numbers…
                        </LoadingIndicator>
                    )}
                </div>
            )}
        </>
    );
}

function Numbers({ overview }: { overview: Overview }) {
    const { accounts, sharing, files, feedback, logsAddress } = overview;

    const sharedItems = sharing.kinds.reduce(
        (sum, { items }) => sum + items,
        0,
    );

    return (
        <>
            <PageSection
                title="Reports and feedback"
                help="What people sent us and you did not finish yet."
            >
                <div className="flex flex-col gap-6">
                    <Figures
                        figures={[
                            openWork(
                                "Reported links",
                                feedback.newCases,
                                feedback.casesInProgress,
                            ),
                            openWork(
                                "Messages from users",
                                feedback.newMessages,
                                feedback.messagesInProgress,
                            ),
                        ]}
                    />

                    <div className="flex flex-wrap gap-3">
                        <ButtonLink href="/admin/reports" variant="outline">
                            Show the reports
                        </ButtonLink>
                        <ButtonLink
                            href="/admin/reports/feedback"
                            variant="outline"
                        >
                            Show the feedback
                        </ButtonLink>
                    </div>
                </div>
            </PageSection>

            <PageSection
                title="Users"
                help="An account counts as a user when its email is confirmed. Owners can restore a deleted account for 30 days."
            >
                <div className="flex flex-col gap-6">
                    <Figures
                        figures={[
                            { name: "Users", value: accounts.users },
                            { name: "New users", value: accounts.newUsers },
                            { name: "Logged in now", value: accounts.loggedIn },
                            {
                                name: "Email not confirmed",
                                value: accounts.waiting,
                            },
                            {
                                name: "Blocked accounts",
                                value: accounts.blocked,
                            },
                            {
                                name: "Deleted accounts",
                                value: accounts.deleted,
                            },
                        ]}
                    />
                    <ButtonLink
                        href="/admin/users"
                        variant="outline"
                        className="w-fit"
                    >
                        Show the users
                    </ButtonLink>
                </div>
            </PageSection>

            <PageSection
                title="Sharing"
                help="Everything that people share, also what nobody can open anymore. What the owner deleted does not count."
            >
                <div className="flex flex-col gap-8">
                    <Figures
                        figures={[
                            { name: "Shared things", value: sharedItems },
                            { name: "New opens", value: sharing.newOpens },
                            {
                                name: "From people without an account",
                                value: sharing.itemsOfGuests,
                            },
                        ]}
                    />
                    <SharedKinds kinds={sharing.kinds} />
                </div>
            </PageSection>

            <PageSection
                title="Files"
                help="What the users uploaded, private and shared."
            >
                <Figures
                    figures={[
                        { name: "Files", value: files.files },
                        {
                            name: "Files in the trash",
                            value: files.filesInTheTrash,
                            detail:
                                files.filesInTheTrash > 0
                                    ? fileSize(files.bytesInTheTrash)
                                    : undefined,
                        },
                    ]}
                />
            </PageSection>

            <PageSection
                title="Space and traffic"
                help="What the plans of our services allow for the whole app. The team gets an email at 80% and at 95%."
            >
                <div className="flex max-w-xl flex-col gap-7">
                    <SpaceMeter
                        label="Files and photos"
                        space={files.storage}
                    />
                    <SpaceMeter
                        label="Uploads and downloads in 30 days"
                        space={files.traffic}
                    />
                    <SpaceMeter label="Database" space={files.database} />
                </div>
            </PageSection>

            {logsAddress && (
                <PageSection
                    title="Logs"
                    help="They stay at the service that keeps them, and open in a new tab."
                >
                    <a
                        href={logsAddress}
                        target="_blank"
                        rel="noreferrer"
                        className={buttonVariants({ variant: "outline" })}
                    >
                        <ExternalLinkIcon aria-hidden="true" />
                        Open the logs
                    </a>
                </PageSection>
            )}
        </>
    );
}

/** New things and the ones in progress together, because both still wait for the admin. */
function openWork(name: string, isNew: number, inProgress: number): Figure {
    return {
        name,
        value: isNew + inProgress,
        detail:
            inProgress > 0
                ? `${inProgress.toLocaleString("en")} in progress`
                : undefined,
    };
}

function SpaceMeter({
    label,
    space: { usedBytes, maxBytes },
}: {
    label: string;
    space: Overview["files"]["storage"];
}) {
    return (
        <Meter
            label={label}
            used={usedBytes}
            max={maxBytes}
            detail={`${fileSize(usedBytes)} of ${fileSize(maxBytes)}`}
        />
    );
}
