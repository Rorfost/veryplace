/*
 * Example content for the previews on the home page. Everything belongs to one person, Raj, so
 * the whole page tells one story: work, a course for others, and normal life. Nothing here is a real person, link or file.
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
    { kind: "collection", title: "Photo course", detail: "5 things" },
    { kind: "note", title: "Your first photo", detail: "Edited today" },
    { kind: "task", title: "Take ten photos", detail: "Due Friday" },
    { kind: "link", title: "/photo-course", detail: "380 opens" },
    { kind: "file", title: "photo-exercises.pdf", detail: "1.2 MB" },
    {
        kind: "secret",
        title: "Photo studio Wi-Fi",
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
    { kind: "task", title: "Record the podcast", detail: "Due next month" },
    {
        kind: "bookmark",
        title: "How to start a podcast",
        detail: "sound.example",
    },
    { kind: "file", title: "podcast-cover.png", detail: "2.1 MB" },
    {
        kind: "bookmark",
        title: "The best dosa batter, step by step",
        detail: "kitchen.example",
    },
    { kind: "note", title: "Books to read", detail: "Edited last week" },
    {
        kind: "bookmark",
        title: "How light changes a picture",
        detail: "light.example",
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
    name: "Photo course",
    link: "veryplace.example/s/raj/photo-course",
    sections: [
        {
            title: "Start here",
            items: [
                { kind: "note", title: "Your first photo", detail: "Today" },
                {
                    kind: "file",
                    title: "photo-exercises.pdf",
                    detail: "1.2 MB",
                },
                { kind: "task", title: "Take ten photos", detail: "Friday" },
            ],
        },
        {
            title: "Go further",
            items: [
                {
                    kind: "bookmark",
                    title: "How light changes a picture",
                    detail: "light.example",
                },
                { kind: "file", title: "next-lesson.pdf", detail: "1.8 MB" },
            ],
        },
    ] as { title: string; items: SampleItem[] }[],
};

export const tasks: SampleTask[] = [
    { title: "Pay the rent", when: "Today", isToday: true, isUrgent: true },
    {
        title: "Send the client the draft",
        when: "Today",
        isToday: true,
        isDone: true,
    },
    { title: "Answer the new comments", when: "Tomorrow" },
    { title: "Take ten photos", when: "Friday" },
    { title: "Order the cake for Mum", when: "In 2 weeks" },
    { title: "Record the podcast", when: "Next month" },
];

export const notes = [
    {
        title: "Your first photo",
        start: "Turn your back to the window",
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
        title: "How light changes a picture",
        site: "light.example",
        group: "Photos",
    },
    {
        title: "The best dosa batter, step by step",
        site: "kitchen.example",
        group: "Food",
    },
    {
        title: "How to start a podcast",
        site: "sound.example",
        group: "Ideas",
    },
    {
        title: "Pottery classes for Mum",
        site: "claystudio.example",
        group: "Gifts",
    },
    {
        title: "Colors that work together",
        site: "color.example",
        group: "Photos",
    },
    {
        title: "A quiet reading list for Sunday",
        site: "reader.example",
        group: "Books",
    },
];

export const files: SampleItem[] = [
    { kind: "file", title: "photo-exercises.pdf", detail: "1.2 MB" },
    { kind: "file", title: "rent-agreement.pdf", detail: "840 KB" },
    { kind: "file", title: "podcast-cover.png", detail: "2.1 MB" },
    { kind: "file", title: "mum-60th-invite.pdf", detail: "320 KB" },
    { kind: "file", title: "next-lesson.pdf", detail: "1.8 MB" },
    { kind: "file", title: "yoga-class.pdf", detail: "210 KB" },
    { kind: "file", title: "window-light.jpg", detail: "640 KB" },
];

export const sharedLinks: SampleItem[] = [
    { kind: "link", title: "/photo-course", detail: "380 opens" },
    { kind: "secret", title: "/studio-wifi", detail: "Opens once" },
    { kind: "file", title: "/rent-receipt", detail: "Password" },
    { kind: "note", title: "/dosa", detail: "Until Sunday" },
    { kind: "file", title: "/invite", detail: "First 60 people" },
    { kind: "link", title: "/meet", detail: "Turned off" },
    { kind: "file", title: "/yoga", detail: "12 opens" },
];
