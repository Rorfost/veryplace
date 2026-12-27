import { z } from "zod";
import { toLinkAddress } from "./link-address";

export const linkSchema = z.object({
    address: z
        .string()
        .refine(
            (typed) => toLinkAddress(typed) !== undefined,
            "Enter an address, such as example.com.",
        ),
});

export type LinkValues = z.infer<typeof linkSchema>;
