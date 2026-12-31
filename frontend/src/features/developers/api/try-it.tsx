"use client";

import { useState } from "react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { fileSize } from "@/lib/file-size";
import { CodeBox } from "./code-box";
import type { Parameter } from "./contract";

type Result = { status: number; milliseconds: number; text: string };

type Values = Record<string, string>;

function toAddress(path: string, parameters: Parameter[], values: Values) {
    const query = new URLSearchParams();
    let address = path;

    for (const { name, place } of parameters) {
        const value = values[name]?.trim() ?? "";

        if (place === "path") {
            address = address.replace(`{${name}}`, encodeURIComponent(value));
        } else if (place === "query" && value) {
            query.set(name, value);
        }
    }

    return `/api/v1${address}${query.size > 0 ? `?${query}` : ""}`;
}

async function readText(response: Response) {
    const type = response.headers.get("Content-Type") ?? "";

    if (type.includes("json")) {
        return JSON.stringify(await response.json(), null, 4);
    }

    const { size } = await response.blob();

    return size > 0 ? `${type}, ${fileSize(size)}` : "The answer is empty.";
}

/** Sends a real request with the login of this browser. Only for GET, because it changes nothing. */
export function TryIt({
    path,
    parameters,
}: {
    path: string;
    parameters: Parameter[];
}) {
    const [values, setValues] = useState<Values>({});
    const [result, setResult] = useState<Result>();
    const [isSending, setIsSending] = useState(false);
    const [hasFailed, setHasFailed] = useState(false);

    async function send(event: React.FormEvent) {
        event.preventDefault();
        setIsSending(true);
        setHasFailed(false);

        const startedAt = performance.now();

        try {
            const response = await fetch(toAddress(path, parameters, values), {
                headers: Object.fromEntries(
                    parameters
                        .filter(
                            ({ place, name }) =>
                                place === "header" && values[name],
                        )
                        .map(({ name }) => [name, values[name]]),
                ),
            });
            const milliseconds = Math.round(performance.now() - startedAt);

            setResult({
                status: response.status,
                milliseconds,
                text: await readText(response),
            });
        } catch {
            setResult(undefined);
            setHasFailed(true);
        } finally {
            setIsSending(false);
        }
    }

    return (
        <form onSubmit={send} className="flex flex-col gap-4">
            {parameters.length > 0 && (
                <div className="grid gap-4 sm:grid-cols-2">
                    {parameters.map(({ name, isRequired }) => (
                        <Field key={name}>
                            <FieldLabel>
                                <span translate="no">{name}</span>
                                {!isRequired && " (optional)"}
                            </FieldLabel>
                            <Input
                                value={values[name] ?? ""}
                                required={isRequired}
                                autoComplete="off"
                                spellCheck={false}
                                onChange={({ target }) =>
                                    setValues({
                                        ...values,
                                        [name]: target.value,
                                    })
                                }
                            />
                        </Field>
                    ))}
                </div>
            )}

            <Button
                type="submit"
                variant="outline"
                loading={isSending}
                className="self-start"
            >
                Send the request
            </Button>

            <div role="status" className="flex flex-col gap-2">
                {hasFailed && (
                    <Alert variant="error">
                        The server did not answer. Check your connection.
                    </Alert>
                )}
                {result && (
                    <>
                        <p>
                            Status {result.status}, after {result.milliseconds}{" "}
                            ms
                        </p>
                        <CodeBox code={result.text} label="Copy the answer" />
                    </>
                )}
            </div>
        </form>
    );
}
