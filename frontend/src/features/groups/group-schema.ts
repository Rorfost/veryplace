import { z } from "zod";
import { toGroupName } from "./find-groups";
import { type GroupKind, groupKinds } from "./group-kinds";

export const groupSchema = (kind: GroupKind) =>
    z.object({
        name: z
            .string()
            .transform((typed) => toGroupName(kind, typed))
            .pipe(
                z
                    .string()
                    .min(1, `Enter a name for the ${groupKinds[kind].word}.`),
            ),
    });

export type GroupValues = z.infer<ReturnType<typeof groupSchema>>;
