import { z } from "zod";

export const renameFileSchema = z.object({
    name: z
        .string()
        .trim()
        .min(1, "Enter a name.")
        .max(255, "Use at most 255 characters.")
        .regex(/^[^/\\]*$/, "A name cannot have / or \\."),
});

export type RenameFileValues = z.infer<typeof renameFileSchema>;
