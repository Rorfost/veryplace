import type { GuestItem } from "@/features/sharing/guests/guest-items";

/** What a browser remembers about a short link that was made without an account. */
export const someGuestItem: GuestItem = {
    id: "8d3c0e58-54cb-4f0a-8a6e-0e6a6a0a7d11",
    key: "a-secret-key",
    kind: "link",
    shortUrl: "https://veryplace.example/s/k7m2xq9r",
    label: "goa-hotels.example/rooms",
    expiresAt: "2099-01-23T10:00:00Z",
};
