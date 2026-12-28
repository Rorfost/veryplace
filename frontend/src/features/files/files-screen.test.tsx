import {
    fireEvent,
    render,
    screen,
    waitFor,
    within,
} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { fakeBackend } from "@/test/fake-backend";
import { fakeUploads } from "@/test/fake-uploads";
import { someFile } from "@/test/some-file";
import { FilesScreen } from "./files-screen";
import type { FileStorage, SavedFile } from "./queries";
import { UploadsProvider } from "./upload/uploads-provider";

const MB = 1024 * 1024;

afterEach(() => {
    vi.useRealTimers();
    window.history.replaceState(null, "", "/");
});

const space = (changes: Partial<FileStorage> = {}) => ({
    status: 200,
    body: {
        enabled: true,
        usedBytes: 5 * MB,
        trashBytes: 0,
        maxBytes: null,
        ...changes,
    },
});

const list = (
    items: Partial<SavedFile>[],
    nextCursor: string | null = null,
) => ({
    status: 200,
    body: {
        items: items.map((item) => ({ ...someFile, ...item })),
        nextCursor,
    },
});

/** The page first asks for the files, and then for the space. Later, it is the other way around. */
function openFiles() {
    render(
        <UploadsProvider>
            <FilesScreen />
            <Toaster />
        </UploadsProvider>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const rows = () =>
    within(screen.getByRole("region", { name: "Your files" })).getAllByRole(
        "listitem",
    );

const choose = (user: ReturnType<typeof userEvent.setup>, ...files: File[]) =>
    user.upload(screen.getByLabelText("Files to upload"), files);

function largeFile(name: string, size: number) {
    const file = new File(["x"], name);
    Object.defineProperty(file, "size", { value: size });

    return file;
}

test("shows the files with a page and a download for each", async () => {
    fakeBackend(
        list([{}, { id: "2", name: "photo.jpg", sizeBytes: 700 * 1024 }]),
        space({ trashBytes: 2 * MB }),
    );
    openFiles();

    const page = await screen.findByRole("link", { name: "Trip to Goa.pdf" });
    expect(page).toHaveAttribute("href", `/files/${someFile.id}`);
    expect(rows()[0]).toHaveTextContent("2.4 MB3 January 2027");
    expect(rows()[1]).toHaveTextContent("photo.jpg");

    expect(
        screen.getByRole("link", { name: "Download Trip to Goa.pdf" }),
    ).toHaveAttribute("href", `/api/v1/files/${someFile.id}/content`);

    const trash = await screen.findByRole("link", { name: "the trash" });
    expect(trash).toHaveAttribute("href", "/trash");
    expect(trash.closest("p")).toHaveTextContent(
        "Your files use 5 MB. 2 MB of it are in the trash.",
    );
});

test("shows the limit when this user has one", async () => {
    fakeBackend(list([{}]), space({ maxBytes: 1024 * MB }));
    openFiles();

    expect(
        await screen.findByText("Your files use 5 MB of 1 GB."),
    ).toBeVisible();
});

test("shows older files after a click", async () => {
    const requests = fakeBackend(
        list([{}], "0197c0de"),
        space(),
        list([{ id: "2", name: "old.zip" }]),
    );
    const user = openFiles();

    await user.click(await screen.findByRole("button", { name: "Show older" }));

    expect(await screen.findByRole("link", { name: "old.zip" })).toBeVisible();
    expect(rows()).toHaveLength(2);
    expect(requests[2].path).toBe("/files?cursor=0197c0de");
});

test("says what this page is for while it is empty", async () => {
    fakeBackend(list([]), space());
    openFiles();

    expect(await screen.findByText(/^Keep your files here/)).toBeVisible();
    expect(screen.getByRole("button", { name: "Choose files" })).toBeEnabled();
});

test("can load the files again after a problem", async () => {
    fakeBackend(
        { status: 400, body: { code: "BAD_REQUEST", detail: "No luck." } },
        space(),
        list([{}]),
    );
    const user = openFiles();

    expect(await screen.findByText("No luck.")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Try again" }));

    expect(
        await screen.findByRole("link", { name: "Trip to Goa.pdf" }),
    ).toBeVisible();
});

test("without a storage, the user sees the files but cannot use them", async () => {
    fakeBackend(list([{}]), space({ enabled: false }));
    openFiles();

    expect(
        await screen.findByText("Files are turned off at the moment"),
    ).toBeVisible();
    expect(
        await screen.findByRole("link", { name: "Trip to Goa.pdf" }),
    ).toBeVisible();
    expect(
        screen.queryByRole("link", { name: /^Download/ }),
    ).not.toBeInTheDocument();
    expect(
        screen.queryByRole("button", { name: "Choose files" }),
    ).not.toBeInTheDocument();
});

test("uploads files and shows how much is done", async () => {
    const uploads = fakeUploads();
    fakeBackend(
        list([]),
        space(),
        // After each file, the page asks again.
        space(),
        list([{ name: "a.txt" }]),
        space(),
        list([{ id: "2", name: "b.txt" }, { name: "a.txt" }]),
    );
    const user = openFiles();
    await screen.findByText(/^Keep your files here/);

    await choose(user, largeFile("a.txt", 10 * MB), new File(["b"], "b.txt"));

    await waitFor(() => expect(uploads).toHaveLength(1));
    expect(uploads[0]).toMatchObject({
        address: "POST /api/v1/files",
        headers: { "X-XSRF-TOKEN": "token" },
    });
    expect(screen.getByText("Uploading file 1 of 2")).toBeVisible();

    uploads[0].send(0.42);
    expect(screen.getByRole("progressbar", { name: "a.txt" })).toHaveAttribute(
        "aria-valuenow",
        "42",
    );
    expect(screen.getByText("4.2 MB of 10 MB")).toBeVisible();

    // Everything is sent, but our server is not ready.
    uploads[0].send(1);
    expect(screen.getByText("Saving…")).toBeVisible();
    expect(screen.queryByText("100%")).not.toBeInTheDocument();

    await uploads[0].answer(201, someFile);
    expect(await screen.findByRole("link", { name: "a.txt" })).toBeVisible();
    expect(screen.getByText("Uploading file 2 of 2")).toBeVisible();

    await uploads[1].answer(201, someFile);
    expect(await screen.findByRole("link", { name: "b.txt" })).toBeVisible();
    expect(screen.queryByRole("progressbar")).not.toBeInTheDocument();
    expect((await screen.findAllByText("2 files uploaded"))[0]).toBeVisible();
});

test("refuses an empty and a large file before the upload", async () => {
    const uploads = fakeUploads();
    fakeBackend(list([]), space());
    const user = openFiles();
    await screen.findByText(/^Keep your files here/);

    await choose(
        user,
        new File([], "empty.txt"),
        largeFile("movie.mp4", 20 * MB + 1),
    );

    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("2 files could not be uploaded");
    expect(alert).toHaveTextContent("empty.txtThis file is empty.");
    expect(alert).toHaveTextContent("movie.mp4This file is larger than 20 MB.");
    expect(
        screen.queryByRole("button", { name: "Try again" }),
    ).not.toBeInTheDocument();
    expect(uploads).toHaveLength(0);

    await user.click(screen.getByRole("button", { name: "Close" }));

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Choose files" })).toHaveFocus();
});

test("says that an upload failed only once, but on every page", async () => {
    const uploads = fakeUploads();
    fakeBackend(list([{}]), space());
    const user = openFiles();
    await screen.findByRole("link", { name: "Trip to Goa.pdf" });

    window.history.replaceState(null, "", "/files");
    await choose(user, new File(["a"], "page.html"));
    await waitFor(() => expect(uploads).toHaveLength(1));
    await uploads[0].answer(400, {
        code: "WEB_PAGE_NOT_ALLOWED",
        detail: "We cannot keep a web page.",
    });

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "We cannot keep a web page.",
    );
    expect(screen.queryByText(/says why/)).not.toBeInTheDocument();

    // Another page does not show the reason.
    window.history.replaceState(null, "", "/links");
    await choose(user, new File(["b"], "other.html"));
    await waitFor(() => expect(uploads).toHaveLength(2));
    await uploads[1].answer(400, {
        code: "WEB_PAGE_NOT_ALLOWED",
        detail: "We cannot keep a web page.",
    });

    expect(
        (await screen.findAllByText("The page “Files” says why."))[0],
    ).toBeVisible();
});

test("an upload without space can start again", async () => {
    const uploads = fakeUploads();
    fakeBackend(list([{}]), space(), space(), list([{}]));
    const user = openFiles();
    await screen.findByRole("link", { name: "Trip to Goa.pdf" });

    await choose(user, new File(["a"], "a.txt"));
    await waitFor(() => expect(uploads).toHaveLength(1));
    await uploads[0].answer(409, {
        code: "STORAGE_FULL",
        detail: "VeryPlace has no space.",
    });

    expect(await screen.findByText("VeryPlace has no space.")).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Try again" }));

    await waitFor(() => expect(uploads).toHaveLength(2));
    expect(uploads[1].file.name).toBe("a.txt");
    expect(screen.queryByText("VeryPlace has no space.")).toBeNull();
});

test("cancels an upload", async () => {
    const uploads = fakeUploads();
    fakeBackend(list([]), space());
    const user = openFiles();
    await screen.findByText(/^Keep your files here/);

    await choose(user, new File(["a"], "a.txt"));
    await waitFor(() => expect(uploads).toHaveLength(1));
    await user.click(screen.getByRole("button", { name: "Cancel" }));

    expect(uploads[0].wasCancelled).toBe(true);
    await waitFor(() =>
        expect(screen.queryByRole("progressbar")).not.toBeInTheDocument(),
    );
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Choose files" })).toHaveFocus();
});

test("the browser asks before it closes the page during an upload", async () => {
    const uploads = fakeUploads();
    fakeBackend(list([]), space(), space(), list([{}]));
    const user = openFiles();
    await screen.findByText(/^Keep your files here/);
    // It returns false when the page asked the browser to wait.
    const canClose = () =>
        fireEvent(window, new Event("beforeunload", { cancelable: true }));

    expect(canClose()).toBe(true);

    await choose(user, new File(["a"], "a.txt"));
    await waitFor(() => expect(uploads).toHaveLength(1));
    expect(canClose()).toBe(false);

    await uploads[0].answer(201, someFile);
    await waitFor(() => expect(canClose()).toBe(true));
});

test("takes files that the user drops on the page, but no folder", async () => {
    const uploads = fakeUploads();
    fakeBackend(list([]), space());
    openFiles();
    await screen.findByText(/^Keep your files here/);

    const item = (name: string, isDirectory: boolean) => ({
        getAsFile: () => new File(["a"], name),
        webkitGetAsEntry: () => ({ isDirectory }),
    });
    const dataTransfer = {
        types: ["Files"],
        items: [item("a.txt", false), item("Photos", true)],
    };

    // It returns false when the browser may not open the file by itself.
    expect(fireEvent.dragOver(document.body, { dataTransfer })).toBe(false);
    expect(screen.getByText("Drop them to upload")).toBeVisible();

    expect(fireEvent.drop(document.body, { dataTransfer })).toBe(false);
    expect(screen.queryByText("Drop them to upload")).not.toBeInTheDocument();

    await waitFor(() => expect(uploads).toHaveLength(1));
    expect(uploads[0].file.name).toBe("a.txt");
    expect(screen.getByRole("alert")).toHaveTextContent(
        "PhotosThis is a folder. Put it into a ZIP file first.",
    );
});

test("a word that somebody drags over the page is not a file", async () => {
    fakeBackend(list([]), space());
    openFiles();
    await screen.findByText(/^Keep your files here/);

    const dataTransfer = { types: ["text/plain"], items: [] };

    expect(fireEvent.dragOver(document.body, { dataTransfer })).toBe(true);
    expect(screen.queryByText("Drop them to upload")).not.toBeInTheDocument();
});
