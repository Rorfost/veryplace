import type { FileShare, SavedFile } from "@/features/files/queries";
import { toAnOwnThing } from "@/features/access/own-thing";

/** For tests. */
export const someFile: SavedFile = {
    id: "0197c0de-0000-7000-8000-000000000003",
    access: toAnOwnThing,
    name: "Trip to Goa.pdf",
    contentType: "application/pdf",
    sizeBytes: 2.4 * 1024 * 1024,
    createdAt: "2024-01-03T10:00:00Z",
    share: null,
};

/** For tests. */
export const someShare: FileShare = {
    url: "https://veryplace.example/s/f1l3abcd",
    name: null,
    status: "ACTIVE",
    blockReason: null,
    opensAt: null,
    expiresAt: null,
    hasPassword: false,
    maxOpens: null,
    openCount: 0,
    visitorsCanEdit: false,
    createdAt: "2024-01-03T10:00:00Z",
};
