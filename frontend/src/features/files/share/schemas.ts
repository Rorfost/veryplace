import { z } from "zod";
import { shareOptionsShape } from "@/features/sharing/options/share-options-values";

export const shareSchema = z.object(shareOptionsShape);
