"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { LoadingProblem } from "@/components/loading-problem";
import { PageSection } from "@/components/page-section";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { LoadingIndicator } from "@/components/ui/spinner";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toast";
import { ANNOUNCEMENT_KEY } from "@/features/announcement/announcement-bar";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import type { components } from "@/lib/api-types";
import { toDayAndTime } from "@/lib/day-name";
import { HISTORY_KEY } from "../history/queries";
import { SystemHeading, systemSections } from "./system-heading";

type Controls = ApiAnswer<"get", "/admin/controls">;
type Part = Controls["switches"][number]["part"];
type NewAnnouncement = components["schemas"]["ShowAnnouncementRequest"];

const CONTROLS_KEY = ["admin", "controls"];
const MAX_LETTERS = 300;

const switchTexts: Record<Part, { title: string; text: string }> = {
    SIGN_UP: {
        title: "New accounts",
        text: "People can sign up, also with Google. When it is off, everybody who has an account can still log in.",
    },
    GUEST_SHARING: {
        title: "Sharing without an account",
        text: "Visitors can share a link or a text. Everything that is shared already still opens.",
    },
    UPLOADS: {
        title: "New files",
        text: "Users can upload files and pictures. When it is off, they can still open and download everything.",
    },
};

const kinds = [
    { value: "INFO", label: "News" },
    { value: "WARNING", label: "Warning" },
] as const;

const lengths = [
    { value: "1", label: "1 hour" },
    { value: "24", label: "1 day" },
    { value: "168", label: "7 days" },
    { value: "", label: "Until I remove it" },
] as const;

const HOUR = 60 * 60 * 1000;

/** What the admin can change for everybody, without a new version. */
export function ControlsScreen() {
    const controls = useQuery<Controls, ApiError>({
        queryKey: CONTROLS_KEY,
        queryFn: ({ signal }) => api.get("/admin/controls", { signal }),
    });
    const { data, error } = controls;

    return (
        <>
            <SystemHeading />

            {data ? (
                <div className={systemSections}>
                    <SwitchSection switches={data.switches} />
                    <AnnouncementSection
                        announcement={data.announcement}
                        now={controls.dataUpdatedAt}
                    />
                </div>
            ) : error ? (
                <LoadingProblem
                    title="We could not load the controls"
                    message={error.message}
                    loading={controls.isFetching}
                    onTryAgain={() => controls.refetch()}
                />
            ) : (
                <LoadingIndicator>Loading the controls…</LoadingIndicator>
            )}
        </>
    );
}

/** Every change answers with all controls, and is a new entry in the history. */
function useChangeControls<Change>(
    change: (change: Change) => Promise<Controls>,
) {
    const queryClient = useQueryClient();

    return useMutation<Controls, ApiError, Change>({
        mutationFn: change,
        onSuccess: (controls) => {
            queryClient.setQueryData(CONTROLS_KEY, controls);
            void queryClient.invalidateQueries({ queryKey: HISTORY_KEY });
            void queryClient.invalidateQueries({ queryKey: ANNOUNCEMENT_KEY });
        },
    });
}

function SwitchSection({ switches }: { switches: Controls["switches"] }) {
    const change = useChangeControls(
        ({ part, isOn }: { part: Part; isOn: boolean }) =>
            api.put(withIds("/admin/controls/switches/{part}", { part }), {
                isOn,
            }),
    );

    return (
        <PageSection
            title="Switches"
            help="For an attack, or when a plan of our services is almost full. A change counts at once."
        >
            <div className="flex max-w-xl flex-col gap-6">
                {switches.map(({ part, isOn }) => (
                    <SwitchRow
                        key={part}
                        {...switchTexts[part]}
                        isOn={
                            change.isPending && change.variables.part === part
                                ? change.variables.isOn
                                : isOn
                        }
                        onChange={(isOn) =>
                            change.mutate(
                                { part, isOn },
                                { onError: showProblem },
                            )
                        }
                    />
                ))}
            </div>
        </PageSection>
    );
}

function AnnouncementSection({
    announcement,
    now,
}: {
    announcement: Controls["announcement"];
    now: number;
}) {
    const remove = useChangeControls(() =>
        api.delete("/admin/controls/announcement"),
    );

    return (
        <PageSection
            title="Message to everybody"
            help="It stands at the top of every page, also for visitors, until somebody closes it. Never write a secret here."
        >
            <div className="flex max-w-xl flex-col gap-8">
                {announcement && (
                    <div className="flex flex-col items-start gap-3">
                        <Alert
                            variant={
                                announcement.kind === "WARNING"
                                    ? "warning"
                                    : "info"
                            }
                        >
                            <AlertTitle dir="auto">
                                {announcement.text}
                            </AlertTitle>
                            <AlertDescription>
                                {announcement.shownUntil
                                    ? `People see it until ${toDayAndTime(announcement.shownUntil, now)}`
                                    : "People see it until you remove it"}
                            </AlertDescription>
                        </Alert>
                        <ConfirmDialog
                            trigger={
                                <Button variant="outline">
                                    Remove the message
                                </Button>
                            }
                            title="Remove the message?"
                            description="Nobody sees it anymore."
                            confirmLabel="Remove the message"
                            onConfirm={async () => {
                                await remove.mutateAsync(undefined);
                            }}
                        />
                    </div>
                )}

                <AnnouncementForm hasOne={announcement !== null} />
            </div>
        </PageSection>
    );
}

function AnnouncementForm({ hasOne }: { hasOne: boolean }) {
    const [kind, setKind] = useState<NewAnnouncement["kind"]>("INFO");
    const [text, setText] = useState("");
    const [hours, setHours] = useState<(typeof lengths)[number]["value"]>("24");
    const [problem, setProblem] = useState<string>();
    const show = useChangeControls((announcement: NewAnnouncement) =>
        api.put("/admin/controls/announcement", announcement),
    );

    function submit(event: React.FormEvent) {
        event.preventDefault();

        if (text.trim() === "") {
            setProblem("Write the message first.");
            return;
        }

        setProblem(undefined);
        show.mutate(
            {
                kind,
                text,
                ...(hours && {
                    shownUntil: new Date(
                        Date.now() + Number(hours) * HOUR,
                    ).toISOString(),
                }),
            },
            {
                onSuccess: () => {
                    setText("");
                    toast.add({
                        type: "success",
                        title: "Everybody sees the message now",
                    });
                },
                onError: (error) => setProblem(error.message),
            },
        );
    }

    return (
        <form onSubmit={submit} noValidate className="flex flex-col gap-5">
            <Field invalid={problem !== undefined}>
                <FieldLabel>
                    {hasOne ? "Write a new message" : "Message"}
                </FieldLabel>
                <Textarea
                    dir="auto"
                    rows={2}
                    maxLength={MAX_LETTERS}
                    value={text}
                    onChange={({ target }) => setText(target.value)}
                    className="min-h-20"
                />
                <FieldError>{problem}</FieldError>
            </Field>

            <Field>
                <FieldLabel>Kind</FieldLabel>
                <ChoiceGroup
                    options={kinds}
                    value={kind}
                    onValueChange={setKind}
                />
            </Field>

            <Field>
                <FieldLabel>How long</FieldLabel>
                <ChoiceGroup
                    options={lengths}
                    value={hours}
                    onValueChange={setHours}
                />
            </Field>

            <Button
                type="submit"
                loading={show.isPending}
                className="self-start"
            >
                Show the message
            </Button>
        </form>
    );
}
