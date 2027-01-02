import {
    createEvent,
    fireEvent,
    render,
    screen,
    waitFor,
    within,
} from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { usePathname } from "next/navigation";
import { beforeEach, expect, test, vi } from "vitest";
import PrivatePageError from "@/app/(app)/error";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { AppShell } from "@/features/shell/app-shell";
import { asha } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { fakeUploads } from "@/test/fake-uploads";
import { fillIn } from "@/test/fill-in";
import { prepareScreenshot } from "./screenshot";

vi.mock("next/navigation", () => ({
    usePathname: vi.fn(),
    useRouter: vi.fn(),
}));

// The test browser cannot draw pictures.
vi.mock("./screenshot");

const original = new File(["large"], "Goa.png", { type: "image/png" });
const smaller = new File(["small"], "screenshot.jpg", { type: "image/jpeg" });
const sent = { status: 201, body: { id: "42" } };

beforeEach(() => {
    vi.mocked(usePathname).mockReturnValue("/links");
    vi.mocked(prepareScreenshot).mockReset().mockResolvedValue(smaller);

    vi.spyOn(URL, "createObjectURL").mockReturnValue("blob:picture");
    vi.spyOn(URL, "revokeObjectURL").mockReturnValue();
});

function openApp({ photosEnabled = true, page = <h1>My page</h1> } = {}) {
    render(
        <LoginWatcher account={{ ...asha, photosEnabled }}>
            <AppShell>{page}</AppShell>
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

async function openForm(user: UserEvent) {
    await user.click(screen.getByRole("button", { name: /^Your account:/ }));
    await user.click(
        await screen.findByRole("menuitem", { name: "Send feedback" }),
    );

    return screen.findByRole("dialog", { name: "Send feedback" });
}

const send = (user: UserEvent) =>
    user.click(screen.getByRole("button", { name: "Send feedback" }));

/** A toast is also a "dialog", so look for the name. */
const isClosed = () =>
    waitFor(() =>
        expect(
            screen.queryByRole("dialog", { name: "Send feedback" }),
        ).not.toBeInTheDocument(),
    );

/** Like a real drop or paste. The test browser cannot make one by itself. */
function dataWith(file: File, ...otherTypes: string[]) {
    return { files: [file], types: ["Files", ...otherTypes] };
}

test("sends the message with the page and the size of the window", async () => {
    const user = openApp();
    const form = await openForm(user);
    const requests = fakeBackend(sent);

    // The user sees everything that we save.
    expect(
        within(form).getByText(/We also save your account/),
    ).toHaveTextContent(
        /this page \(\/links\).*browser and its system.*size of the window.*asha@example\.com/,
    );

    await user.click(within(form).getByRole("radio", { name: "Idea" }));
    await fillIn(user, "What is your idea?", "  Folders for my links  ");
    await send(user);

    expect(await screen.findByText("Feedback sent")).toBeInTheDocument();
    await isClosed();
    expect(requests).toEqual([
        {
            path: "/feedback",
            body: {
                kind: "IDEA",
                message: "Folders for my links",
                page: "/links",
                windowWidth: window.innerWidth,
                windowHeight: window.innerHeight,
            },
        },
    ]);
});

test("keeps the message when the user closes the form, until it is sent", async () => {
    const user = openApp();
    await openForm(user);
    await fillIn(user, "What happened?", "The list is empty.");
    await user.keyboard("{Escape}");
    await isClosed();

    await openForm(user);
    expect(screen.getByLabelText("What happened?")).toHaveValue(
        "The list is empty.",
    );

    fakeBackend(sent);
    await send(user);
    await isClosed();

    await openForm(user);
    expect(screen.getByLabelText("What happened?")).toHaveValue("");
});

test.each([
    ["", "Enter a message."],
    ["   ", "Enter a message."],
    ["a".repeat(5001), "Use at most 5,000 characters. You have 5,001."],
])("refuses a message that is empty or too long", async (message, problem) => {
    const user = openApp();
    const requests = fakeBackend();
    await openForm(user);

    if (message) {
        await fillIn(user, "What happened?", message);
    }

    await send(user);

    expect(await screen.findByText(problem)).toBeInTheDocument();
    expect(requests).toEqual([]);
});

test("shows why it did not work, and keeps the message", async () => {
    const user = openApp();
    await openForm(user);
    await fillIn(user, "What happened?", "The list is empty.");
    fakeBackend("no connection");

    await send(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(/connection/);
    expect(screen.getByLabelText("What happened?")).toHaveValue(
        "The list is empty.",
    );
});

test("sends a picture after the message", async () => {
    const user = openApp();
    await openForm(user);
    await fillIn(user, "What happened?", "The list is empty.");
    await user.upload(screen.getByLabelText("Picture"), original);

    expect(await screen.findByAltText("Your picture")).toHaveAttribute(
        "src",
        "blob:picture",
    );
    expect(prepareScreenshot).toHaveBeenCalledWith(original, expect.anything());

    const requests = fakeBackend(sent);
    const uploads = fakeUploads();
    await send(user);

    await waitFor(() => expect(uploads).toHaveLength(1));
    expect(requests).toHaveLength(1);
    expect(uploads[0].address).toBe("POST /api/v1/feedback/42/screenshot");
    // Never the file of the user, because it can be too large and hold hidden details.
    expect(uploads[0].file.name).toBe("screenshot.jpg");
    expect(screen.getByRole("dialog")).toBeInTheDocument();

    await uploads[0].answer(201, null);

    expect(await screen.findByText("Feedback sent")).toBeInTheDocument();
    await isClosed();

    await openForm(user);
    expect(screen.queryByAltText("Your picture")).not.toBeInTheDocument();
});

test("says when only the picture did not arrive", async () => {
    const user = openApp();
    await openForm(user);
    await fillIn(user, "What happened?", "The list is empty.");
    await user.upload(screen.getByLabelText("Picture"), original);
    await screen.findByAltText("Your picture");

    fakeBackend(sent);
    const uploads = fakeUploads();
    await send(user);
    await waitFor(() => expect(uploads).toHaveLength(1));
    await uploads[0].loseConnection();

    expect(
        await screen.findByText("Feedback sent, but without the picture"),
    ).toBeInTheDocument();
    await isClosed();
});

test("removes the picture, and keeps the focus in the form", async () => {
    const user = openApp();
    await openForm(user);
    await user.upload(screen.getByLabelText("Picture"), original);
    await screen.findByAltText("Your picture");

    await user.click(screen.getByRole("button", { name: "Remove" }));

    expect(screen.queryByAltText("Your picture")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Add a picture" })).toHaveFocus();
});

test("shows why a picture does not work", async () => {
    const user = openApp();
    await openForm(user);
    vi.mocked(prepareScreenshot).mockRejectedValue(
        new Error("This browser cannot open the picture."),
    );

    await user.upload(screen.getByLabelText("Picture"), original);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "This browser cannot open the picture.",
    );
});

test("takes a picture from the clipboard, but a text stays a text", async () => {
    const user = openApp();
    await openForm(user);
    const field = screen.getByLabelText("What happened?");

    // Excel copies a text together with a picture of it.
    fireEvent.paste(field, { clipboardData: dataWith(original, "text/plain") });
    expect(prepareScreenshot).not.toHaveBeenCalled();

    fireEvent.paste(field, { clipboardData: dataWith(original) });
    expect(await screen.findByAltText("Your picture")).toBeInTheDocument();
});

test("takes a dropped picture, and the page behind gets nothing", async () => {
    const user = openApp();
    await openForm(user);
    const pageBehind = vi.fn();
    window.addEventListener("dragover", pageBehind);
    window.addEventListener("drop", pageBehind);

    const over = createEvent.dragOver(document.body, {
        dataTransfer: dataWith(original),
    });
    fireEvent(document.body, over);
    // Otherwise the browser opens the picture in place of our page.
    expect(over.defaultPrevented).toBe(true);
    expect(screen.getByText("Drop it to add it")).toBeInTheDocument();

    fireEvent.drop(document.body, { dataTransfer: dataWith(original) });

    expect(await screen.findByAltText("Your picture")).toBeInTheDocument();
    expect(pageBehind).not.toHaveBeenCalled();

    window.removeEventListener("dragover", pageBehind);
    window.removeEventListener("drop", pageBehind);
});

test("asks for no picture when no storage service is connected", async () => {
    const user = openApp({ photosEnabled: false });
    await openForm(user);

    fireEvent.paste(screen.getByLabelText("What happened?"), {
        clipboardData: dataWith(original),
    });

    expect(
        screen.queryByRole("button", { name: "Add a picture" }),
    ).not.toBeInTheDocument();
    expect(prepareScreenshot).not.toHaveBeenCalled();
});

test("the menu of a phone closes and opens the form", async () => {
    const user = openApp();
    await user.click(screen.getByRole("button", { name: "Open your account" }));
    const menu = await screen.findByRole("dialog", { name: "Account" });

    await user.click(
        within(menu).getByRole("button", { name: "Send feedback" }),
    );

    expect(
        await screen.findByRole("dialog", { name: "Send feedback" }),
    ).toBeInTheDocument();
    await waitFor(() =>
        expect(
            screen.queryByRole("dialog", { name: "Account" }),
        ).not.toBeInTheDocument(),
    );
});

test("a page that did not open lets the user tell us", async () => {
    const user = openApp({ page: <PrivatePageError retry={() => {}} /> });

    await user.click(screen.getByRole("button", { name: "Tell us about it" }));

    expect(
        await screen.findByRole("dialog", { name: "Send feedback" }),
    ).toBeInTheDocument();
});
