import { z } from "zod";
import { toGroupName } from "./find-groups";

export const tagSchema = z.object({
    name: z
        .string()
        .transform((typed) => toGroupName("tag", typed))
        .pipe(z.string().min(1, "Enter a name for the tag.")),
});

export type TagValues = z.infer<typeof tagSchema>;
