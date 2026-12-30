/*
 * Makes the data for the API guide in developer mode out of the API contract of the backend. The real
 * site is built only from this folder, so it needs its own copy. "--check" changes nothing, and fails
 * when the copy is old.
 */
import { readFileSync, writeFileSync } from "node:fs";

/** Our contract uses "anyOf" only for an object that can be null. One word is easier to read. */
const simplify = (key, value) =>
    value?.anyOf ? { ...value.anyOf[0], canBeNull: true } : value;

const contract = JSON.parse(
    readFileSync(new URL("../../backend/openapi.json", import.meta.url)),
    simplify,
);
const target = new URL(
    "../src/features/developers/api/contract.json",
    import.meta.url,
);

const BASE = "/api/v1";

const toSlug = (name) =>
    name
        .toLowerCase()
        .replace(/[^a-z]+/g, "-")
        .replace(/^-|-$/g, "");

/** Some errors are shared, and each description has one line for each code. */
function errorsOf(responses) {
    return Object.entries(responses)
        .filter(([status]) => status >= 400)
        .flatMap(([status, response]) => {
            const { description } = response.$ref
                ? contract.components.responses[response.$ref.split("/").at(-1)]
                : response;

            return description.split("\n").map((line) => {
                // The addresses for programs that watch the app answer without a code.
                const [, code, text] = /^(\w+): (.*)$/.exec(line) ?? [
                    line,
                    "",
                    line,
                ];

                return { status: Number(status), code, text };
            });
        });
}

/** The first kind of content, such as JSON. */
function contentOf(content) {
    const [type, body] = Object.entries(content ?? {})[0] ?? [];

    return type ? { type, schema: body.schema ?? null } : null;
}

function toOperation(path, method, operation) {
    const [status, answer] = Object.entries(operation.responses).find(
        ([status]) => status < 400,
    );
    const needed = operation.security[0] ?? {};

    return {
        id: operation.operationId,
        chapter: toSlug(operation.tags[0]),
        method: method.toUpperCase(),
        path: path.replace(BASE, ""),
        summary: operation.summary,
        description: operation.description,
        needsLogin: "login" in needed,
        needsCsrfToken: "csrfToken" in needed,
        parameters: (operation.parameters ?? []).map(
            ({ name, in: place, required, description, schema }) => ({
                name,
                place,
                isRequired: required ?? false,
                description: description ?? "",
                schema,
            }),
        ),
        body: contentOf(operation.requestBody?.content),
        answer: { status: Number(status), ...contentOf(answer.content) },
        errors: errorsOf(operation.responses),
    };
}

const chapters = Object.fromEntries(
    contract.tags.map(({ name, description }) => [
        name,
        { slug: toSlug(name), name, description },
    ]),
);

const parts = contract["x-tagGroups"].map(({ name, tags }) => ({
    name,
    chapters: tags.map((tag) => chapters[tag]),
}));

const operations = Object.entries(contract.paths).flatMap(([path, methods]) =>
    Object.entries(methods).map(([method, operation]) =>
        toOperation(path, method, operation),
    ),
);

/** One line for each entry, so a change in Git shows only what is different. */
const lines = (entries) => entries.join(",\n");

const text = `{
"parts": [
${lines(parts.map((part) => JSON.stringify(part)))}
],
"operations": [
${lines(operations.map((operation) => JSON.stringify(operation)))}
],
"schemas": {
${lines(
    Object.entries(contract.components.schemas).map(
        ([name, schema]) =>
            `${JSON.stringify(name)}: ${JSON.stringify(schema)}`,
    ),
)}
}
}
`;

if (process.argv.includes("--check")) {
    const saved = readFileSync(target, "utf8").replaceAll("\r\n", "\n");

    if (saved !== text) {
        console.error('The API guide is old. Run "make api" to update it.');
        process.exit(1);
    }
} else {
    writeFileSync(target, text);
}
