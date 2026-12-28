import { z } from "zod";

export const turnOffSchema = z.object({
    reason: z.enum(["SPAM", "PHISHING", "HARMFUL"], {
        error: "Choose a reason.",
    }),
});

export type TurnOffValues = z.infer<typeof turnOffSchema>;
