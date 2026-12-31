import { ApiError } from "@/lib/api-client";
import type { Note, NoteGroups } from "../queries";
import { isEmptyText, isSameText, type NoteText, textOf } from "./note-text";

/** How long we wait after the last letter. */
const AFTER_TYPING = 1000;

/** The longest time without saving, for somebody who writes without a break. */
const WHILE_TYPING = 10_000;

/** Without a connection, each next try comes later. */
const TRY_AGAIN_AFTER = [3000, 10_000, 30_000];

export type SaveState =
    | { status: "saved" | "saving" }
    /**
     * VeryPlace does not answer, or the login has ended. "isKept" is false when the browser cannot
     * keep the text after the page closes.
     */
    | { status: "waiting"; isKept: boolean; needsLogin: boolean }
    /** Trying again does not help, for example because the note is too long. */
    | { status: "refused"; message: string }
    /** Another device saved another text, so the user must choose. */
    | { status: "changed"; newest: Note }
    /** Another device deleted the note. */
    | { status: "deleted" };

export type WrittenNote = Pick<Note, "version" | "changedAt"> &
    // Only after the first time.
    Partial<Pick<Note, "access">>;

type SendOptions = {
    /** The page closes, so nobody waits for the answer. */
    isLeaving: boolean;
};

/** How a saver talks to VeryPlace and to the storage of the browser. */
export type SaverHelpers = {
    create: (text: NoteText, options: SendOptions) => Promise<WrittenNote>;
    write: (
        text: NoteText,
        version: number,
        options: SendOptions,
    ) => Promise<WrittenNote>;
    loadNewest: () => Promise<Note>;
    onSaved: (text: NoteText, written: WrittenNote) => void;
    /** Returns false when the browser cannot keep it. */
    keepDraft: (text: NoteText, version: number | null) => boolean;
    deleteDraft: () => void;
};

export type SaverStart = {
    text: NoteText;
    /** Empty for a new note. */
    version: number | null;
    /** True for a draft, which VeryPlace does not have yet. */
    isUnsent: boolean;
    /** Where a new note goes. */
    groups?: NoteGroups;
};

/**
 * Saves the text of one note while the user writes it. It sends one text at a time, and never
 * writes over the text of another device.
 */
export class NoteSaver {
    private readonly helpers: SaverHelpers;
    private readonly listeners = new Set<() => void>();

    private current: NoteText;
    private version: number | null;

    /** What VeryPlace had at the start and what we sent since then. Only the last two matter. */
    private known: NoteText[];

    private hasChange: boolean;
    /** Something inside of the note needs it, so even an empty one gets saved. */
    private isNeeded = false;
    private state: SaveState = { status: "saved" };

    private timer?: ReturnType<typeof setTimeout>;
    private changedSince?: number;
    private running?: Promise<void>;
    private failures = 0;
    /** Only then it saves by itself. Before that, only "saveNow" does something. */
    private isOpen = false;

    constructor(
        { text, version, isUnsent }: SaverStart,
        helpers: SaverHelpers,
    ) {
        this.helpers = helpers;
        this.current = text;
        this.version = version;
        this.known = [text];
        this.hasChange = isUnsent;

        if (isUnsent) {
            this.state = { status: "saving" };
        }
    }

    /* ---- For React ---- */

    subscribe = (listener: () => void) => {
        this.listeners.add(listener);

        return () => this.listeners.delete(listener);
    };

    getState = () => this.state;

    getTitle = () => this.current.title;

    get text() {
        return this.current;
    }

    /** False for a note that is only in this browser until now. */
    get isInVeryPlace() {
        return this.version !== null;
    }

    /* ---- Writing ---- */

    /** After every letter. */
    write(change: Partial<NoteText>) {
        this.current = { ...this.current, ...change };
        this.hasChange = true;

        if (this.isWaitingForTheUser) {
            this.keep();
            this.tell();
            return;
        }

        if (this.state.status !== "waiting") {
            this.state = { status: "saving" };
        }

        this.tell();
        this.saveSoon();
    }

    /** Saves now, for example when the user opens another note. */
    async saveNow(options: SendOptions = { isLeaving: false }) {
        if (options.isLeaving && this.hasChange) {
            // The browser may stop everything at any moment.
            this.keep();
        }

        await this.running;
        await this.save(options);
    }

    /** A picture needs a note that VeryPlace already has. Returns false when that did not work. */
    async makeSureItExists() {
        if (!this.isInVeryPlace) {
            this.isNeeded = true;
            this.hasChange = true;
            await this.saveNow();
        }

        return this.isInVeryPlace;
    }

    /** Something is better now, for example the user has a connection again. */
    async tryAgain() {
        if (this.state.status === "waiting") {
            this.state = { ...this.state, needsLogin: false };
            await this.saveNow();
        }
    }

    /** The user looks at the note (again). */
    open() {
        this.isOpen = true;

        if (this.hasChange && !this.isWaitingForTheUser) {
            this.saveSoon();
        }
    }

    /** The user left the note. A text that does not reach VeryPlace now stays as a draft. */
    close() {
        this.isOpen = false;
        clearTimeout(this.timer);

        void this.saveNow({ isLeaving: true });
    }

    /** The note is gone, so there is nothing to save anymore. */
    stop() {
        this.isOpen = false;
        this.hasChange = false;
        clearTimeout(this.timer);
        this.helpers.deleteDraft();
    }

    /* ---- Texts from other devices ---- */

    /** Takes a newer text, but only when the user wrote nothing since then. */
    accept(newest: Note) {
        const isNewer = newest.version > (this.version ?? 0);

        if (!isNewer || this.hasChange || this.running) {
            return false;
        }

        this.take(newest);

        return true;
    }

    /** The user does not need the own text anymore. */
    take(newest: Note) {
        this.version = newest.version;
        this.current = textOf(newest);
        this.known = [this.current];
        this.finish();
    }

    /** After the user took a note out of the trash, to save the own text in it. */
    async continueWith(newest: Note) {
        if (!this.hasChange) {
            this.take(newest);
            return;
        }

        this.setState({ status: "saving" });
        this.compareWith(newest);

        if (!this.isWaitingForTheUser) {
            await this.save();
        }
    }

    /* ---- Inside ---- */

    private get isWaitingForTheUser() {
        return (
            this.state.status === "changed" || this.state.status === "deleted"
        );
    }

    private get needsLogin() {
        return this.state.status === "waiting" && this.state.needsLogin;
    }

    private saveSoon() {
        const now = Date.now();
        this.changedSince ??= now;

        const latest = this.changedSince + WHILE_TYPING - now;
        this.saveAfter(Math.max(0, Math.min(AFTER_TYPING, latest)));
    }

    private saveAfter(milliseconds: number) {
        clearTimeout(this.timer);
        this.timer = setTimeout(() => void this.save(), milliseconds);
    }

    private save(options: SendOptions = { isLeaving: false }) {
        // The running one looks for new changes at its end.
        this.running ??= this.send(options).finally(() => {
            this.running = undefined;

            const hasMore = this.hasChange && this.state.status === "saving";

            if (hasMore && this.isOpen) {
                this.saveSoon();
            }
        });

        return this.running;
    }

    private async send(options: SendOptions) {
        clearTimeout(this.timer);
        this.changedSince = undefined;

        // A text that VeryPlace refused waits for the next letter, which sets another state.
        const isRefused = this.state.status === "refused";

        if (!this.hasChange || this.isWaitingForTheUser || isRefused) {
            return;
        }

        if (this.needsLogin) {
            // Another try would only ask the user to log in again and again.
            this.keep();
            return;
        }

        const text = this.current;

        if (this.version === null && !this.isNeeded && isEmptyText(text)) {
            // The user changed their mind before anything was saved.
            this.finish();
            return;
        }

        const isKept = this.keep();
        this.known = [this.known.at(-1)!, text];

        try {
            const written = await this.sendText(text, options);

            this.version = written.version;
            this.known = [text];
            this.failures = 0;
            this.helpers.onSaved(text, written);

            if (this.current === text) {
                this.finish();
            } else {
                this.setState({ status: "saving" });
            }
        } catch (error) {
            await this.handle(error, isKept);
        }
    }

    private sendText(text: NoteText, options: SendOptions) {
        return this.version === null
            ? this.helpers.create(text, options)
            : this.helpers.write(text, this.version, options);
    }

    private async handle(error: unknown, isKept: boolean) {
        const { code, status, message, retryAfterSeconds } = toApiError(error);

        if (code === "NOTE_CHANGED" || code === "NOTE_EXISTS") {
            await this.checkNewest(isKept);
            return;
        }

        if (code === "NOTE_NOT_FOUND") {
            this.setState({ status: "deleted" });
            return;
        }

        if (code === "UNAUTHORIZED") {
            this.setState({ status: "waiting", isKept, needsLogin: true });
            return;
        }

        const mayWorkLater = status === 0 || status === 429 || status >= 500;

        if (!mayWorkLater) {
            this.setState({ status: "refused", message });
            return;
        }

        this.setState({ status: "waiting", isKept, needsLogin: false });

        const nextTry =
            TRY_AGAIN_AFTER[this.failures] ?? TRY_AGAIN_AFTER.at(-1)!;
        this.failures++;

        if (this.isOpen) {
            this.saveAfter(
                retryAfterSeconds ? retryAfterSeconds * 1000 : nextTry,
            );
        }
    }

    private async checkNewest(isKept: boolean) {
        let newest: Note;

        try {
            newest = await this.helpers.loadNewest();
        } catch (error) {
            await this.handle(error, isKept);
            return;
        }

        this.compareWith(newest);
    }

    /** Often it is our own text, and only the answer got lost on the way. */
    private compareWith(newest: Note) {
        const isOurs = this.known.some((text) =>
            isSameText(text, textOf(newest)),
        );

        if (isOurs) {
            this.version = newest.version;
            this.setState({ status: "saving" });
        } else {
            this.setState({ status: "changed", newest });
        }
    }

    private keep() {
        return this.helpers.keepDraft(this.current, this.version);
    }

    private finish() {
        this.hasChange = false;
        this.helpers.deleteDraft();
        this.setState({ status: "saved" });
    }

    private setState(state: SaveState) {
        this.state = state;
        this.tell();
    }

    private tell() {
        this.listeners.forEach((listener) => listener());
    }
}

function toApiError(error: unknown) {
    if (error instanceof ApiError) {
        return error;
    }

    // Nothing that we know. The text stays in the browser, and we try again.
    return new ApiError("", { status: 0, code: "NO_CONNECTION" });
}
