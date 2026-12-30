import { MoreDetails } from "@/components/more-details";
import { CodeBox } from "./code-box";
import { schemas, type Operation } from "./contract";
import { fieldsOf, schemaInWords, toField } from "./describe-schema";
import { FieldList } from "./field-list";
import { MethodMark } from "./method-mark";
import { toCurl } from "./to-curl";
import { TryIt } from "./try-it";

/** Everything about one address: what it does, what it needs, and what comes back. */
export function OperationSection({ operation }: { operation: Operation }) {
    const { id, method, path, summary, description, parameters, errors } =
        operation;

    return (
        <section
            id={id}
            aria-labelledby={`${id}-name`}
            className="scroll-mt-6 border-t py-8"
        >
            <h2
                id={`${id}-name`}
                className="font-display text-xl font-bold tracking-tight text-pretty"
            >
                {summary}
            </h2>

            <p className="mt-2 flex items-start gap-3">
                <MethodMark method={method} />
                <code
                    translate="no"
                    className="pt-0.5 font-mono text-sm wrap-anywhere"
                >
                    /api/v1{path}
                </code>
            </p>

            <p className="mt-3 max-w-prose text-pretty">{description}</p>
            <p className="mt-1 text-muted-foreground">{whoCanUse(operation)}</p>

            <div className="mt-5 grid gap-x-10 gap-y-6 @4xl:grid-cols-2">
                <SendPart operation={operation} />
                <AnswerPart operation={operation} />
            </div>

            <div className="mt-4 flex flex-col">
                <MoreDetails title={`Errors (${errors.length})`}>
                    <ul>
                        {errors.map(({ status, code, text }) => (
                            <li
                                key={`${status} ${code}`}
                                className="flex gap-4 py-2 not-last:border-b"
                            >
                                <span className="w-9 shrink-0 text-muted-foreground tabular-nums">
                                    {status}
                                </span>
                                <span className="min-w-0">
                                    {code && (
                                        <code
                                            translate="no"
                                            className="font-mono text-sm font-semibold wrap-anywhere"
                                        >
                                            {code}
                                        </code>
                                    )}
                                    <span className="block text-pretty">
                                        {text}
                                    </span>
                                </span>
                            </li>
                        ))}
                    </ul>
                </MoreDetails>

                <MoreDetails title="Command for curl">
                    <CodeBox
                        code={toCurl(operation, schemas)}
                        label="Copy the command"
                    />
                </MoreDetails>

                {method === "GET" && (
                    <MoreDetails title="Try it with my account">
                        <TryIt path={path} parameters={parameters} />
                    </MoreDetails>
                )}
            </div>
        </section>
    );
}

function whoCanUse({ path, needsLogin, needsCsrfToken }: Operation) {
    if (path.startsWith("/admin")) {
        return "Only for the admin. Everybody else gets 404.";
    }

    const login = needsLogin ? "Needs a login" : "Works without a login";

    return needsCsrfToken ? `${login} and a CSRF token.` : `${login}.`;
}

const partTitle = "font-semibold";

function SendPart({
    operation: { parameters, body },
}: {
    operation: Operation;
}) {
    const fields = [
        ...parameters.map(
            ({ name, schema, isRequired, description, place }) => ({
                ...toField(name, { ...schema, description }, isRequired, {
                    schemas,
                }),
                type: `${toField(name, schema, isRequired, { schemas }).type}, in the ${place}`,
            }),
        ),
        ...(body?.schema ? fieldsOf(body.schema, schemas) : []),
    ];

    return (
        <div className="min-w-0">
            <h3 className={partTitle}>Send</h3>
            {fields.length > 0 ? (
                <FieldList fields={fields} showsOptional />
            ) : (
                <p className="py-2.5 text-muted-foreground">Nothing.</p>
            )}
        </div>
    );
}

function AnswerPart({
    operation: {
        answer: { status, type, schema },
    },
}: {
    operation: Operation;
}) {
    const fields = schema ? fieldsOf(schema, schemas) : [];
    const isJson = type === "application/json" && schema;

    return (
        <div className="min-w-0">
            <h3 className={partTitle}>
                Get back{" "}
                <span className="font-normal text-muted-foreground tabular-nums">
                    {status}
                    {isJson && `, ${schemaInWords(schema, schemas)}`}
                </span>
            </h3>
            {fields.length > 0 ? (
                <FieldList fields={fields} />
            ) : (
                <p className="py-2.5 text-muted-foreground">
                    {status === 204
                        ? "Nothing. The status says that it worked."
                        : status === 302
                          ? "Another page opens."
                          : isJson
                            ? "Only this value."
                            : "A file, a picture or an empty answer."}
                </p>
            )}
        </div>
    );
}
