import {
    CheckIcon,
    ClockIcon,
    LoaderIcon,
    TriangleAlertIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { countOf } from "@/lib/count-of";
import { timeAgo } from "@/lib/time-ago";
import { jobTextOf } from "./job-texts";
import { useStartJob } from "./mutations";
import { describeNextTry } from "./next-try";
import type { Job } from "./queries";

const problemIcon = { icon: TriangleAlertIcon, tone: "warning" } as const;

const icons = {
    NEW: { icon: ClockIcon, tone: "quiet" },
    RUNNING: { icon: LoaderIcon, tone: "soft" },
    WORKED: { icon: CheckIcon, tone: "soft" },
    FAILED: problemIcon,
    LATE: problemIcon,
} as const satisfies Record<Job["status"], unknown>;

export const hasProblem = ({ status }: Job) =>
    status === "FAILED" || status === "LATE";

type JobRowProps = {
    job: Job;
    /** When the list arrived, in milliseconds. */
    now: number;
    onStarted: () => void;
};

/** One background job, how it is doing, and a button to start it. */
export function JobRow({ job, now, onStarted }: JobRowProps) {
    const start = useStartJob(job.name);
    const { title, description, thing = "thing" } = jobTextOf(job.name);

    function handleStart() {
        onStarted();
        start.mutate(undefined, {
            onSuccess: () =>
                toast.add({ type: "success", title: `Started: ${title}` }),
            onError: (error) =>
                toast.add({
                    type: "error",
                    title: `Not started: ${title}`,
                    description: error.message,
                }),
        });
    }

    return (
        <li className="flex gap-4 py-4 not-last:border-b first:pt-0">
            {/* The job can work while single things fail. */}
            <IconBox
                {...(job.failedItems > 0 ? problemIcon : icons[job.status])}
            />

            <div className="flex min-w-0 flex-1 flex-col gap-x-6 gap-y-3 @xl:flex-row @xl:justify-between">
                <div className="flex min-w-0 flex-col gap-1">
                    <h3 className="font-semibold text-pretty">{title}</h3>
                    <p className="text-pretty text-muted-foreground">
                        {description}
                    </p>
                    <p className="tabular-nums">{describeState(job, now)}</p>

                    {job.failedItems > 0 && job.nextTryAt && (
                        <p className="font-medium text-warning tabular-nums">
                            {countOf(job.failedItems, thing)} did not work.{" "}
                            {describeNextTry(job.nextTryAt, now)}
                        </p>
                    )}
                </div>

                <Button
                    variant="outline"
                    size="sm"
                    className="w-fit shrink-0"
                    loading={start.isPending || job.status === "RUNNING"}
                    onClick={handleStart}
                >
                    Start now <span className="sr-only">{title}</span>
                </Button>
            </div>
        </li>
    );
}

function describeState(job: Job, now: number) {
    const { status, lastRunAt, lastWorkedAt } = job;

    if (status === "NEW" || (status === "LATE" && !lastRunAt)) {
        return "Did not run yet";
    }

    if (status === "RUNNING") {
        return "Is running now";
    }

    if (status === "WORKED" && lastRunAt) {
        return `Worked ${timeAgo(lastRunAt, now)}`;
    }

    const worked = lastWorkedAt
        ? `Worked for the last time ${timeAgo(lastWorkedAt, now)}.`
        : "It never worked.";

    return status === "FAILED" && lastRunAt
        ? `Failed ${timeAgo(lastRunAt, now)}. ${worked}`
        : `Did not finish for 3 hours. ${worked}`;
}
