/*
 * Example content for the previews on the home page. Everything belongs to one person, Raj, so
 * the whole page tells one story. Nothing here is a real person, link or file.
 */

import type { ItemKind } from "@/components/item-kinds";

export type SampleItem = {
    kind: ItemKind;
    title: string;
    detail: string;
};

export type SampleTask = {
    title: string;
    when: string;
    isToday?: boolean;
    isDone?: boolean;
    isUrgent?: boolean;
};

/** What the search of the home page looks through. */
const searchableItems: SampleItem[] = [
    { kind: "collection", title: "Trip to Goa", detail: "5 things" },
    { kind: "note", title: "Goa trip plan", detail: "Edited today" },
    { kind: "task", title: "Pack for Goa", detail: "Due Friday" },
    { kind: "link", title: "/goa-photos", detail: "38 opens" },
    { kind: "file", title: "goa-tickets.pdf", detail: "1.2 MB" },
    {
        kind: "secret",
        title: "Goa hotel Wi-Fi",
        detail: "Can be opened once",
    },
    { kind: "task", title: "Pay the rent", detail: "Due today" },
    { kind: "file", title: "rent-agreement.pdf", detail: "840 KB" },
    {
        kind: "note",
        title: "Rent agreement, the main points",
        detail: "Edited in March",
    },
    { kind: "link", title: "/rent-receipt", detail: "Password" },
    { kind: "note", title: "Gift ideas for Mum", detail: "Edited yesterday" },
    {
        kind: "task",
        title: "Order the cake for Mum",
        detail: "Due in 2 weeks",
    },
    {
        kind: "bookmark",
        title: "Pottery classes for Mum",
        detail: "claystudio.example",
    },
    { kind: "file", title: "mum-60th-invite.pdf", detail: "320 KB" },
    { kind: "task", title: "Renew passport", detail: "Due next month" },
    {
        kind: "bookmark",
        title: "How to renew your passport",
        detail: "passport.example",
    },
    { kind: "file", title: "passport-scan.jpg", detail: "2.1 MB" },
    {
        kind: "bookmark",
        title: "The best dosa batter, step by step",
        detail: "kitchen.example",
    },
    { kind: "note", title: "Books to read", detail: "Edited last week" },
    {
        kind: "bookmark",
        title: "Ferry times, Panaji to Divar",
        detail: "ferry.example",
    },
    {
        kind: "note",
        title: "Lemon rice, the way Nani makes it",
        detail: "Edited in May",
    },
];

export function findItems(text: string): SampleItem[] {
    const words = text.trim().toLowerCase();

    if (words === "") {
        return [];
    }

    return searchableItems.filter((item) =>
        item.title.toLowerCase().includes(words),
    );
}

/* ---- What the app preview shows ---- */

/** The things in it are the same as in the other lists. */
export const sampleCollection = {
    name: "Trip to Goa",
    link: "veryplace.example/s/raj/goa",
    sections: [
        {
            title: "Before we go",
            items: [
                { kind: "note", title: "Goa trip plan", detail: "Today" },
                { kind: "file", title: "goa-tickets.pdf", detail: "1.2 MB" },
                { kind: "task", title: "Pack for Goa", detail: "Friday" },
            ],
        },
        {
            title: "When we are there",
            items: [
                {
                    kind: "bookmark",
                    title: "Ferry times, Panaji to Divar",
                    detail: "ferry.example",
                },
                { kind: "file", title: "beach-map.png", detail: "1.8 MB" },
            ],
        },
    ] as { title: string; items: SampleItem[] }[],
};

export const tasks: SampleTask[] = [
    { title: "Pay the rent", when: "Today", isToday: true, isUrgent: true },
    {
        title: "Send Meera the photos",
        when: "Today",
        isToday: true,
        isDone: true,
    },
    { title: "Book a taxi to the airport", when: "Tomorrow" },
    { title: "Pack for Goa", when: "Friday" },
    { title: "Order the cake for Mum", when: "In 2 weeks" },
    { title: "Renew passport", when: "Next month" },
];

export const notes = [
    {
        title: "Goa trip plan",
        start: "Fly on Friday evening",
        edited: "Today",
    },
    {
        title: "Gift ideas for Mum",
        start: "Pottery class, silk scarf",
        edited: "Yesterday",
    },
    {
        title: "Books to read",
        start: "Start with the short one",
        edited: "Last week",
    },
    { title: "Lemon rice", start: "The way Nani makes it", edited: "May" },
    {
        title: "Rent agreement",
        start: "11 months, notice 30 days",
        edited: "March",
    },
];

export const bookmarks = [
    {
        title: "Ferry times, Panaji to Divar",
        site: "ferry.example",
        group: "Travel",
    },
    {
        title: "The best dosa batter, step by step",
        site: "kitchen.example",
        group: "Food",
    },
    {
        title: "How to renew your passport",
        site: "passport.example",
        group: "Papers",
    },
    {
        title: "Pottery classes for Mum",
        site: "claystudio.example",
        group: "Gifts",
    },
    {
        title: "Monsoon walks near Panaji",
        site: "trails.example",
        group: "Travel",
    },
    {
        title: "A quiet reading list for the plane",
        site: "reader.example",
        group: "Books",
    },
];

export const files: SampleItem[] = [
    { kind: "file", title: "goa-tickets.pdf", detail: "1.2 MB" },
    { kind: "file", title: "rent-agreement.pdf", detail: "840 KB" },
    { kind: "file", title: "passport-scan.jpg", detail: "2.1 MB" },
    { kind: "file", title: "mum-60th-invite.pdf", detail: "320 KB" },
    { kind: "file", title: "beach-map.png", detail: "1.8 MB" },
    { kind: "file", title: "yoga-class.pdf", detail: "210 KB" },
    { kind: "file", title: "old-town-walk.jpg", detail: "640 KB" },
];

export const sharedLinks: SampleItem[] = [
    { kind: "link", title: "/goa-photos", detail: "38 opens" },
    { kind: "secret", title: "/goa-wifi", detail: "Opens once" },
    { kind: "file", title: "/rent-receipt", detail: "Password" },
    { kind: "note", title: "/dosa", detail: "Until Sunday" },
    { kind: "file", title: "/invite", detail: "First 60 people" },
    { kind: "link", title: "/meet", detail: "Turned off" },
    { kind: "file", title: "/yoga", detail: "12 opens" },
];
