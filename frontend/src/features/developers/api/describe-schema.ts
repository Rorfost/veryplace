import type { Schema } from "./contract";

export type Field = {
    name: string;
    /** In words, such as "text" or "list of objects". */
    type: string;
    isRequired: boolean;
    /** The rules and the explanation. */
    note: string;
    /** What is inside of an object. */
    fields: Field[];
};

type Schemas = Record<string, Schema>;

/** Something that contains itself, such as a folder in a folder, stops here. */
const DEEPEST = 5;

const wordsForFormat: Record<string, string> = {
    uuid: "ID",
    "date-time": "date and time",
    date: "day",
    binary: "file",
};

const wordsForType: Record<string, string> = {
    string: "text",
    integer: "whole number",
    number: "number",
    boolean: "true or false",
    object: "object",
};

export function follow(schema: Schema, schemas: Schemas): Schema {
    return schema.$ref
        ? follow(schemas[schema.$ref.split("/").at(-1)!], schemas)
        : schema;
}

const typesOf = ({ type }: Schema) => [type ?? "object"].flat();

function typeInWords(schema: Schema, schemas: Schemas): string {
    const real = follow(schema, schemas);
    const [type] = typesOf(real).filter((name) => name !== "null");
    const canBeEmpty = schema.canBeNull || typesOf(real).includes("null");

    const words = real.enum
        ? real.enum.filter((value) => value !== null).join(" | ")
        : type === "array"
          ? `list of ${typeInWords(real.items ?? {}, schemas)}`
          : (wordsForFormat[real.format ?? ""] ?? wordsForType[type]);

    return canBeEmpty ? `${words}, or null` : words;
}

/** Such as "1 to 300 characters". */
function limitInWords(
    from: number | undefined,
    to: number | undefined,
    unit: string,
) {
    if (to === undefined) {
        return from ? `at least ${from}${unit}` : "";
    }

    return from ? `${from} to ${to}${unit}` : `at most ${to}${unit}`;
}

function noteOf(schema: Schema, real: Schema) {
    const rules = [
        limitInWords(real.minLength, real.maxLength, " characters"),
        limitInWords(real.minimum, real.maximum, ""),
        limitInWords(real.minItems, real.maxItems, " entries"),
        real.default !== undefined && real.default !== ""
            ? `${String(real.default)} if you leave it out`
            : "",
    ].filter(Boolean);
    const text = schema.description ?? real.description ?? "";
    const rule = rules.join(", ");

    return [text, rule && `${rule[0].toUpperCase()}${rule.slice(1)}.`]
        .filter(Boolean)
        .join(" ");
}

/** The fields of an object, or of the objects in a list. */
export function fieldsOf(schema: Schema, schemas: Schemas, depth = 0): Field[] {
    const real = follow(schema, schemas);

    if (real.items) {
        return fieldsOf(real.items, schemas, depth);
    }

    if (depth === DEEPEST) {
        return [];
    }

    return Object.entries(real.properties ?? {}).map(([name, field]) =>
        toField(name, field, real.required?.includes(name) ?? false, {
            schemas,
            depth,
        }),
    );
}

export function toField(
    name: string,
    schema: Schema,
    isRequired: boolean,
    { schemas, depth = 0 }: { schemas: Schemas; depth?: number },
): Field {
    return {
        name,
        type: typeInWords(schema, schemas),
        isRequired,
        note: noteOf(schema, follow(schema, schemas)),
        fields: fieldsOf(schema, schemas, depth + 1),
    };
}

/** The answer as a whole, such as "a list of objects". */
export const schemaInWords = typeInWords;

/** A body that somebody can copy and change. */
export function exampleOf(
    schema: Schema,
    schemas: Schemas,
    depth = 0,
): unknown {
    const real = follow(schema, schemas);

    if (real.example !== undefined) {
        return real.example;
    }

    if (real.enum) {
        return real.enum[0];
    }

    const [type] = typesOf(real).filter((name) => name !== "null");

    switch (type) {
        case "string":
            return exampleText(real.format);
        case "integer":
        case "number":
            return real.minimum ?? 1;
        case "boolean":
            return true;
        case "array":
            return depth === DEEPEST
                ? []
                : [exampleOf(real.items ?? {}, schemas, depth + 1)];
        default:
            return Object.fromEntries(
                Object.entries(real.properties ?? {})
                    // Only what must be there, so the example stays short.
                    .filter(
                        ([name]) =>
                            depth < DEEPEST &&
                            (real.required?.includes(name) ?? !real.required),
                    )
                    .map(([name, field]) => [
                        name,
                        exampleOf(field, schemas, depth + 1),
                    ]),
            );
    }
}

function exampleText(format: string | undefined) {
    switch (format) {
        case "uuid":
            return "0190c6e2-5b7a-7c11-9d3e-2f1a4b5c6d7e";
        case "date-time":
            return "2027-01-31T18:00:00Z";
        case "date":
            return "2027-01-31";
        default:
            return "text";
    }
}
