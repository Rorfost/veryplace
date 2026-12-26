import type { ApiAnswer } from "@/lib/api-contract";

export type Link = ApiAnswer<"get", "/links/{linkId}">;

/** Every request about the links of the user starts with it. */
export const LINKS_KEY = ["links"];

export const linkKey = (linkId: string) => [...LINKS_KEY, "one", linkId];
