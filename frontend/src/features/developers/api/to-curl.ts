import type { Operation, Schema } from "./contract";
import { exampleOf } from "./describe-schema";

/** The backend on your own computer. The one of the real site answers only to our website. */
const ADDRESS = "http://localhost:8080/api/v1";

/** A command for the terminal. The introduction says how the login gets into "cookies.txt". */
export function toCurl(
    { method, path, needsLogin, needsCsrfToken, body, parameters }: Operation,
    schemas: Record<string, Schema>,
) {
    const query = parameters
        .filter(({ place, isRequired }) => place === "query" && isRequired)
        .map(({ name }) => `${name}={${name}}`)
        .join("&");
    const address = `"${ADDRESS}${path}${query && `?${query}`}"`;

    const options = [
        method !== "GET" && `-X ${method}`,
        (needsLogin || needsCsrfToken) && "-b cookies.txt",
        needsCsrfToken && '-H "X-XSRF-TOKEN: $TOKEN"',
        ...parameters
            .filter(({ place }) => place === "header")
            .map(({ name }) => `-H "${name}: {${name}}"`),
        body?.type === "application/json" &&
            body.schema &&
            `-H "Content-Type: application/json" \\\n  -d '${JSON.stringify(exampleOf(body.schema, schemas))}'`,
        body?.type === "multipart/form-data" && "-F file=@picture.png",
    ].filter(Boolean);

    return ["curl", ...options, address]
        .join(" \\\n  ")
        .replace(" \\\n  ", " ");
}
