import contract from "./contract.json";

/** The part of a JSON schema that our contract uses. */
export type Schema = {
    $ref?: string;
    /** For an object. A text or a number says it in its "type". */
    canBeNull?: boolean;
    type?: string | string[];
    format?: string;
    enum?: (string | null)[];
    description?: string;
    example?: unknown;
    items?: Schema;
    properties?: Record<string, Schema>;
    required?: string[];
    additionalProperties?: Schema | boolean;
    minLength?: number;
    maxLength?: number;
    minimum?: number;
    maximum?: number;
    minItems?: number;
    maxItems?: number;
    default?: unknown;
};

export type Parameter = {
    name: string;
    place: "path" | "query" | "header";
    isRequired: boolean;
    description: string;
    schema: Schema;
};

export type Operation = {
    id: string;
    /** The "slug" of its chapter. */
    chapter: string;
    method: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
    /** Without "/api/v1". */
    path: string;
    summary: string;
    description: string;
    needsLogin: boolean;
    needsCsrfToken: boolean;
    parameters: Parameter[];
    body: { type: string; schema: Schema | null } | null;
    answer: { status: number; type?: string; schema?: Schema | null };
    /** Only the addresses for programs that watch the app have errors without a code. */
    errors: { status: number; code: string; text: string }[];
};

export type Chapter = { slug: string; name: string; description: string };

/** For the server only. It is too large for the browser, so give it only what a page shows. */
export const { parts, operations, schemas } = contract as unknown as {
    parts: { name: string; chapters: Chapter[] }[];
    operations: Operation[];
    schemas: Record<string, Schema>;
};

export const chapters = parts.flatMap((part) => part.chapters);

export const operationsOf = (chapter: string) =>
    operations.filter((operation) => operation.chapter === chapter);
