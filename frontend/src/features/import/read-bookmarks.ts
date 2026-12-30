export type FoundBookmark = {
    url: string;
    title?: string;
    description?: string;
};

/** What one folder of the old browser had. Without a name, it goes into no collection. */
export type BookmarkFolder = { name?: string; bookmarks: FoundBookmark[] };

/** The same limits as in the backend. */
const MAX_TITLE = 200;
const MAX_DESCRIPTION = 1000;

/** The same limit as for the name of a collection. */
const MAX_NAME = 80;

/** All browsers save their bookmarks in this old format. */
export const isBookmarkFile = (page: string) =>
    /<!DOCTYPE\s+NETSCAPE-Bookmark-file-1/i.test(page.slice(0, 1000));

/** Every browser has these. The user never made them, so they are not a topic. */
const FOLDERS_OF_THE_BROWSER =
    /^(bookmarks|bookmarks (bar|toolbar|menu)|other (bookmarks|favou?rites)|mobile bookmarks|favou?rites( bar)?|imported|unsorted bookmarks)$/i;

/**
 * Reads the file in this browser. "DOMParser" runs no program of the page and loads nothing from
 * other websites.
 */
export function readBookmarks(page: string): BookmarkFolder[] {
    const doc = new DOMParser().parseFromString(page, "text/html");
    const folders = new Map<string, BookmarkFolder>();
    const seen = new Set<string>();

    for (const link of doc.querySelectorAll<HTMLAnchorElement>("a[href]")) {
        const url = link.getAttribute("href")!.trim();
        const name = nameOfFolder(link);
        const key = name?.toLowerCase() ?? "";

        // A browser also saves its own pages and small programs.
        if (!/^https?:\/\//i.test(url) || seen.has(url)) {
            continue;
        }

        seen.add(url);

        if (!folders.has(key)) {
            folders.set(key, { name, bookmarks: [] });
        }

        folders.get(key)!.bookmarks.push({
            url,
            title: toLine(link.textContent, MAX_TITLE),
            description: descriptionOf(link),
        });
    }

    // The ones without a folder come last.
    return [...folders.values()].sort(
        (one, other) => Number(!one.name) - Number(!other.name),
    );
}

/** The closest folder that the user made. */
function nameOfFolder(link: Element) {
    for (
        let list = link.closest("dl");
        list;
        list = list.parentElement?.closest("dl") ?? null
    ) {
        const heading = headingOf(list);
        const name = toLine(heading?.textContent, MAX_NAME);

        if (name && !isFolderOfTheBrowser(heading!, name)) {
            return name;
        }
    }
}

/** The name stands before the list. Between them can be a description. */
function headingOf(list: Element) {
    for (
        let before = list.previousElementSibling;
        before;
        before = before.previousElementSibling
    ) {
        if (before.matches("h1, h2, h3")) {
            return before;
        }
    }

    return null;
}

const isFolderOfTheBrowser = (heading: Element, name: string) =>
    heading.matches(
        "h1, [personal_toolbar_folder], [unfiled_bookmarks_folder]",
    ) || FOLDERS_OF_THE_BROWSER.test(name);

function descriptionOf(link: Element) {
    const next = link.closest("dt")?.nextElementSibling;

    return next?.matches("dd")
        ? next.textContent.trim().slice(0, MAX_DESCRIPTION) || undefined
        : undefined;
}

const toLine = (text: string | null | undefined, max: number) =>
    text?.replace(/\s+/g, " ").trim().slice(0, max).trim() || undefined;
