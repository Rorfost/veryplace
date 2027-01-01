"use client";

import { useState } from "react";
import {
    useMutation,
    useQuery,
    useQueryClient,
    type UseMutationResult,
} from "@tanstack/react-query";
import { AtSignIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { LoadingProblem } from "@/components/loading-problem";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { usernameSchema } from "@/features/account/schemas";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { timeAgo } from "@/lib/time-ago";
import { HISTORY_KEY } from "../history/queries";
import { UsersHeading } from "./users-heading";

type BannedUsername = ApiAnswer<"get", "/admin/banned-usernames">[number];

const BANNED_KEY = ["admin", "banned-usernames"];

const pathOf = (username: string) =>
    withIds("/admin/banned-usernames/{username}", { username });

/** The names that nobody can choose. */
export function BannedScreen() {
    const names = useQuery<BannedUsername[], ApiError>({
        queryKey: BANNED_KEY,
        queryFn: ({ signal }) => api.get("/admin/banned-usernames", { signal }),
    });

    return (
        <>
            <UsersHeading />

            <section
                aria-label="Banned names"
                className="flex max-w-5xl flex-col gap-6"
            >
                <BanForm />

                {names.data ? (
                    names.data.length > 0 ? (
                        <ul>
                            {names.data.map((name) => (
                                <NameRow
                                    key={name.username}
                                    name={name}
                                    now={names.dataUpdatedAt}
                                />
                            ))}
                        </ul>
                    ) : (
                        <NoItemsYet text="No name is banned. Our own names, such as “admin”, are always taken and do not stand here." />
                    )
                ) : names.error ? (
                    <LoadingProblem
                        title="We could not load the names"
                        message={names.error.message}
                        loading={names.isFetching}
                        onTryAgain={() => names.refetch()}
                    />
                ) : (
                    <LoadingIndicator>Loading the names…</LoadingIndicator>
                )}
            </section>
        </>
    );
}

/** Both changes also make a new entry in the history. */
function useChangeName(
    change: (username: string) => Promise<void>,
): UseMutationResult<void, ApiError, string> {
    const queryClient = useQueryClient();

    return useMutation({
        mutationFn: change,
        onSuccess: () =>
            Promise.all([
                queryClient.invalidateQueries({ queryKey: BANNED_KEY }),
                queryClient.invalidateQueries({ queryKey: HISTORY_KEY }),
            ]).then(() => undefined),
    });
}

function BanForm() {
    const [typed, setTyped] = useState("");
    const [problem, setProblem] = useState<string>();
    const ban = useChangeName((username) => api.put(pathOf(username)));

    function submit(event: React.FormEvent) {
        event.preventDefault();

        const checked = usernameSchema.safeParse(typed);

        if (!checked.success) {
            setProblem(checked.error.issues[0].message);
            return;
        }

        setProblem(undefined);
        ban.mutate(checked.data, {
            onSuccess: () => {
                setTyped("");
                toast.add({
                    type: "success",
                    title: `Nobody can choose “${checked.data}” now`,
                });
            },
            onError: (error) => setProblem(error.message),
        });
    }

    return (
        <form onSubmit={submit} noValidate>
            <Field invalid={problem !== undefined}>
                <FieldLabel>Ban a name</FieldLabel>
                <div className="flex gap-3">
                    <Input
                        value={typed}
                        autoCapitalize="none"
                        autoComplete="off"
                        spellCheck={false}
                        onChange={({ target }) => setTyped(target.value)}
                    />
                    <Button type="submit" loading={ban.isPending}>
                        Ban
                    </Button>
                </div>
                <FieldDescription>
                    For a name that nobody has. To take a name away from a user,
                    open the page of that user.
                </FieldDescription>
                <FieldError>{problem}</FieldError>
            </Field>
        </form>
    );
}

function NameRow({ name, now }: { name: BannedUsername; now: number }) {
    const allow = useChangeName((username) => api.delete(pathOf(username)));

    return (
        <li className="flex items-center gap-4 py-3 not-last:border-b">
            <IconBox icon={AtSignIcon} tone="quiet" />
            <div className="min-w-0 flex-1">
                <p translate="no" className="font-semibold wrap-anywhere">
                    {name.username}
                </p>
                <p className="text-muted-foreground">
                    Banned {timeAgo(name.bannedAt, now)}
                </p>
            </div>
            <Button
                variant="outline"
                size="sm"
                loading={allow.isPending}
                onClick={() =>
                    allow.mutate(name.username, { onError: showProblem })
                }
            >
                Allow <span className="sr-only">{name.username}</span>
            </Button>
        </li>
    );
}
