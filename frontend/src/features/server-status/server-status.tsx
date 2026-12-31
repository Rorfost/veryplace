"use client";

import { useQuery } from "@tanstack/react-query";
import { DatabaseIcon, HardDriveIcon, type LucideIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { LoadingProblem } from "@/components/loading-problem";
import { PageSection } from "@/components/page-section";
import { Meter } from "@/components/ui/meter";
import { LoadingIndicator } from "@/components/ui/spinner";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { countOf } from "@/lib/count-of";
import { toDayAndTime } from "@/lib/day-name";
import { fileSize } from "@/lib/file-size";
import { Fact, Facts } from "@/features/admin/inbox/facts";

type Server = ApiAnswer<"get", "/health">;
type Service = ApiAnswer<"get", "/health/services">["services"][number];

const serviceLooks: Record<
    Service["name"],
    { name: string; icon: LucideIcon }
> = {
    DATABASE: { name: "Database", icon: DatabaseIcon },
    FILE_STORAGE: { name: "Storage for files", icon: HardDriveIcon },
};

const COMMITS = "https://github.com/Rorfost/veryplace/commit/";

type ServerStatusProps = {
    /** The first word of the keys, so "Refresh" of the admin area also asks the server again. */
    area: "admin" | "developers";
};

/** How the server is doing at this moment. For the admin and for developers, because everybody may know it. */
export function ServerStatus({ area }: ServerStatusProps) {
    const server = useQuery<Server, ApiError>({
        queryKey: [area, "server"],
        queryFn: ({ signal }) => api.get("/health", { signal }),
    });
    const services = useQuery<ApiAnswer<"get", "/health/services">, ApiError>({
        queryKey: [area, "services"],
        queryFn: ({ signal }) => api.get("/health/services", { signal }),
    });
    const problem = server.error ?? services.error;

    if (server.data && services.data) {
        return (
            <>
                <ServerSection
                    server={server.data}
                    now={server.dataUpdatedAt}
                />
                <PageSection
                    title="Services"
                    help="What the server needs to work. We ask each one at most a few times a minute."
                >
                    <ul>
                        {services.data.services.map((service) => (
                            <ServiceRow key={service.name} service={service} />
                        ))}
                    </ul>
                </PageSection>
            </>
        );
    }

    if (problem) {
        return (
            <LoadingProblem
                title="We could not ask the server"
                message={problem.message}
                loading={server.isFetching || services.isFetching}
                onTryAgain={() => {
                    void server.refetch();
                    void services.refetch();
                }}
            />
        );
    }

    return <LoadingIndicator>Asking the server…</LoadingIndicator>;
}

function ServerSection({ server, now }: { server: Server; now: number }) {
    const { usedMemoryBytes, maxMemoryBytes, cpuPercent, version } = server;

    return (
        <PageSection
            title="Server"
            help="It starts again after each new version, and after a longer time without visitors."
        >
            <div className="flex max-w-xl flex-col gap-7">
                <Facts>
                    <Fact name="Runs since">
                        {toDayAndTime(server.startedAt, now)}, for{" "}
                        {toLength(server.runningSeconds)}
                    </Fact>
                    <Fact name="Version">
                        {version ? (
                            <a
                                href={COMMITS + version}
                                target="_blank"
                                rel="noreferrer"
                                translate="no"
                                className="rounded-sm text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                            >
                                {version}
                            </a>
                        ) : (
                            "The host does not say it"
                        )}
                    </Fact>
                </Facts>

                <Meter
                    label="Memory"
                    used={usedMemoryBytes}
                    max={maxMemoryBytes}
                    detail={`${fileSize(usedMemoryBytes)} of ${fileSize(maxMemoryBytes)}`}
                />

                {cpuPercent !== null && (
                    <Meter
                        label="Processor"
                        used={cpuPercent}
                        max={100}
                        detail="What the app uses now"
                    />
                )}
            </div>
        </PageSection>
    );
}

function ServiceRow({ service }: { service: Service }) {
    const { name, icon } = serviceLooks[service.name];
    const isDown = service.status === "DOWN";

    return (
        <li className="flex items-center gap-4 py-3 not-last:border-b first:pt-0">
            <IconBox
                icon={icon}
                tone={
                    isDown
                        ? "warning"
                        : service.status === "OFF"
                          ? "quiet"
                          : "soft"
                }
            />
            <p className="flex-1 font-semibold">{name}</p>
            <p className="text-right text-muted-foreground tabular-nums">
                {describe(service)}
            </p>
        </li>
    );
}

function describe({ status, milliseconds }: Service) {
    switch (status) {
        case "UP":
            return milliseconds === null
                ? "Works"
                : `Works, answers in ${milliseconds} ms`;
        case "DOWN":
            return "Does not answer";
        case "OFF":
            return "Not connected";
    }
}

/** Such as "3 days" or "12 minutes". */
function toLength(seconds: number) {
    const minutes = Math.floor(seconds / 60);
    const hours = Math.floor(minutes / 60);

    if (hours >= 48) {
        return countOf(Math.floor(hours / 24), "day");
    }

    return hours > 0 ? countOf(hours, "hour") : countOf(minutes, "minute");
}
