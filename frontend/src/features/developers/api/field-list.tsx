import type { Field } from "./describe-schema";

/** The fields of a request or an answer. An object shows its own fields below it. */
export function FieldList({
    fields,
    showsOptional = false,
}: {
    fields: Field[];
    /** For a request. In an answer, every field is there. */
    showsOptional?: boolean;
}) {
    return (
        <ul>
            {fields.map((field) => (
                <li key={field.name} className="py-2.5 not-last:border-b">
                    <p className="flex flex-wrap items-baseline gap-x-3 gap-y-0.5">
                        <code
                            translate="no"
                            className="font-mono text-sm font-semibold wrap-anywhere"
                        >
                            {field.name}
                        </code>
                        <span className="text-sm wrap-anywhere text-muted-foreground">
                            {field.type}
                            {showsOptional && !field.isRequired && ", optional"}
                        </span>
                    </p>

                    {field.note && (
                        <p className="mt-0.5 max-w-prose text-pretty">
                            {field.note}
                        </p>
                    )}

                    {field.fields.length > 0 && (
                        <div className="mt-1.5 border-l-2 pl-4">
                            <FieldList
                                fields={field.fields}
                                showsOptional={showsOptional}
                            />
                        </div>
                    )}
                </li>
            ))}
        </ul>
    );
}
