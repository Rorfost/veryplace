import { withIds } from "@/lib/api-path";

/** Where the browser gets the file itself. */
export const contentAddress = (fileId: string) =>
    `/api/v1${withIds("/files/{fileId}/content", { fileId })}`;
