import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { PageSection } from "@/components/page-section";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Alert } from "@/components/ui/alert";
import { LoadingIndicator } from "@/components/ui/spinner";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { ACCOUNT_KEY } from "@/lib/query-client";

type EmailSettings = ApiAnswer<"get", "/email-settings">;

const SETTINGS_KEY = [...ACCOUNT_KEY, "email-settings"];

const topics: { topic: keyof EmailSettings; title: string; text: string }[] = [
    {
        topic: "work",
        title: "Things to do in collections",
        text: "When somebody gives you something, or finishes something in your collection.",
    },
    {
        topic: "votes",
        title: "Votes",
        text: "When somebody asks for your vote, and when a vote of yours ends.",
    },
    {
        topic: "waitingThings",
        title: "Collected things",
        text: "When people sent something for your collections, and before a surprise opens.",
    },
    {
        topic: "follows",
        title: "Collections that you follow",
        text: "One email a day at most for each collection, when something in it is new.",
    },
];

/** Which emails the user wants. Emails about the account itself always come. */
export function NoticeSection() {
    const queryClient = useQueryClient();
    const settings = useQuery<EmailSettings, ApiError>({
        queryKey: SETTINGS_KEY,
        queryFn: ({ signal }) => api.get("/email-settings", { signal }),
    });
    const change = useMutation<EmailSettings, ApiError, EmailSettings>({
        scope: { id: "email settings" },
        mutationFn: (settings) => api.put("/email-settings", settings),
        // The switch moves at once.
        onMutate: (settings) =>
            queryClient.setQueryData(SETTINGS_KEY, settings),
        onError: (error) => {
            showProblem(error);
            void queryClient.invalidateQueries({ queryKey: SETTINGS_KEY });
        },
    });
    const { data } = settings;

    return (
        <PageSection
            title="Emails"
            help="Messages about your password and your account always come."
        >
            {data ? (
                <div className="flex max-w-xl flex-col gap-5">
                    {topics.map(({ topic, title, text }) => (
                        <SwitchRow
                            key={topic}
                            title={title}
                            text={text}
                            isOn={data[topic]}
                            onChange={(isOn) =>
                                change.mutate({ ...data, [topic]: isOn })
                            }
                        />
                    ))}
                </div>
            ) : settings.isError ? (
                <Alert variant="error">{settings.error.message}</Alert>
            ) : (
                <LoadingIndicator>Loading…</LoadingIndicator>
            )}
        </PageSection>
    );
}
