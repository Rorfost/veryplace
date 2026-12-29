import { z } from "zod";

/** The same limits as in the backend. */
export const MAX_NAME = 80;
export const MAX_DESCRIPTION = 1000;

export const collectionSchema = z.object({
    name: z
        .string()
        .trim()
        .min(1, "Enter a name for the collection.")
        .max(MAX_NAME),
    description: z.string().trim().max(MAX_DESCRIPTION),
});
