"use client";

import { useState } from "react";
import { LoadingProblem } from "@/components/loading-problem";
import { PageSection } from "@/components/page-section";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { LoadingIndicator } from "@/components/ui/spinner";
import { countOf } from "@/lib/count-of";
import { EmailSection } from "./email-section";
import { hasProblem, JobRow } from "./job-row";
import { type Job, type Jobs, useJobs } from "./queries";
import { SystemHeading, systemSections } from "./system-heading";

/** Most jobs need less than a second. */
const WATCH_FOR = 30_000;

/** What the backend does by itself, and if it works. */
export function JobsScreen() {
    const [watchUntil, setWatchUntil] = useState(0);
    const { data, dataUpdatedAt, error, isFetching, refetch } =
        useJobs(watchUntil);

    return (
        <>
            <SystemHeading />

            {data ? (
                <Sections
                    jobs={data}
                    now={dataUpdatedAt}
                    onStarted={() => setWatchUntil(Date.now() + WATCH_FOR)}
                />
            ) : error ? (
                <LoadingProblem
                    title="We could not load the background jobs"
                    message={error.message}
                    loading={isFetching}
                    onTryAgain={() => refetch()}
                />
            ) : (
                <LoadingIndicator>
                    Loading the background jobs…
                </LoadingIndicator>
            )}
        </>
    );
}

type SectionsProps = {
    jobs: Jobs;
    /** When the list arrived, in milliseconds. */
    now: number;
    onStarted: () => void;
};

function Sections({ jobs, now, onStarted }: SectionsProps) {
    const problems = jobs.jobs.filter(hasProblem).length;

    return (
        <div className={systemSections}>
            {problems > 0 && (
                <Alert variant="warning" className="max-w-3xl">
                    <AlertTitle>
                        {countOf(problems, "background job")}{" "}
                        {problems === 1 ? "has" : "have"} a problem
                    </AlertTitle>
                    <AlertDescription>
                        Start {problems === 1 ? "it" : "them"} again below. If
                        that does not help, the logs say why.
                    </AlertDescription>
                </Alert>
            )}

            <EmailSection jobs={jobs} now={now} onStarted={onStarted} />

            <PageSection
                title="Background jobs"
                help="They clean up and check things by themselves, at least once an hour. You can start one earlier, and that is always safe."
            >
                <ul className="flex flex-col">
                    {withProblemsFirst(jobs.jobs).map((job) => (
                        <JobRow
                            key={job.name}
                            job={job}
                            now={now}
                            onStarted={onStarted}
                        />
                    ))}
                </ul>
            </PageSection>
        </div>
    );
}

function withProblemsFirst(jobs: Job[]) {
    const rank = (job: Job) =>
        hasProblem(job) ? 0 : job.failedItems > 0 ? 1 : 2;

    return jobs.toSorted((one, other) => rank(one) - rank(other));
}
