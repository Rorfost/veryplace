import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { emptyProfile, nothingShared } from "@/test/no-access";
import type { MyProfile, MyProfileThing } from "../queries";
import { ProfileEditorScreen } from "./profile-editor-screen";

vi.mock("next/link", () => import("@/test/next-link"));

/** What the backend has. */
let profile: MyProfile;

const thing = (
    id: string,
    details: Partial<MyProfileThing> = {},
): MyProfileThing => ({
    id,
    kind: "COLLECTION",
    name: id,
    text: null,
    things: 2,
    path: `/s/${id}`,
    coverPattern: null,
    coverUrl: null,
    whyHidden: null,
    ...details,
});

beforeEach(() => {
    profile = emptyProfile;
    document.cookie = "XSRF-TOKEN=token; path=/";

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, { method, body }: RequestInit) => {
            const path = address.replace("/api/v1", "").split("?")[0];
            const sent = body ? JSON.parse(String(body)) : undefined;

            if (path === "/public-collections") {
                return Response.json({ collections: [], nextCursor: null });
            }

            if (path === "/shared-by-me") {
                return Response.json(nothingShared);
            }

            if (!path.startsWith("/my-profile")) {
                return Response.json({ items: [], nextCursor: null });
            }

            if (method === "PATCH") {
                profile = { ...profile, ...sent };
            } else if (path === "/my-profile/links") {
                profile = {
                    ...profile,
                    links: [{ url: "https://github.com/asha", label: null }],
                };
            } else if (path === "/my-profile/things") {
                const { thingIds } = sent;
                profile = {
                    ...profile,
                    things: thingIds.map((id: string) =>
                        profile.things.find((thing) => thing.id === id),
                    ),
                };

                return new Response(null, { status: 204 });
            }

            return Response.json(profile);
        }),
    );
});

async function openEditor() {
    render(
        <LoginWatcher account={asha}>
            <ProfileEditorScreen />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    await screen.findByText("Only you can see it");

    return userEvent.setup();
}

const preview = () =>
    within(screen.getByRole("complementary", { name: "Preview" }));

test("turns the page on and shows its address", async () => {
    const user = await openEditor();

    await user.click(screen.getByRole("button", { name: "Turn on" }));

    expect(await screen.findByText("Everybody can see it")).toBeVisible();
    expect(screen.getByRole("link", { name: /^Open page/ })).toHaveAttribute(
        "href",
        "/u/asha",
    );
});

test("the preview shows what the user types, before it is saved", async () => {
    const user = await openEditor();

    await user.type(
        screen.getByRole("textbox", { name: "Short text" }),
        "I draw maps.",
    );
    await user.click(screen.getByRole("button", { name: "Add a link" }));
    await user.type(
        screen.getByRole("textbox", { name: "Address" }),
        "github.com/asha",
    );

    expect(preview().getByText("I draw maps.")).toBeInTheDocument();
    expect(preview().getByText("GitHub")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Save links" }));

    expect(await screen.findByText("Links saved")).toBeInTheDocument();
});

test("does not save an address that nobody could open", async () => {
    const user = await openEditor();

    await user.click(screen.getByRole("button", { name: "Add a link" }));
    await user.type(screen.getByRole("textbox", { name: "Address" }), "github");
    await user.click(screen.getByRole("button", { name: "Save links" }));

    expect(
        await screen.findByText("Enter a website or an email address."),
    ).toBeInTheDocument();
    expect(profile.links).toEqual([]);
});

test("says why visitors do not see a thing, and leaves it out of the preview", async () => {
    profile = {
        ...emptyProfile,
        things: [thing("Trip"), thing("Recipes", { whyHidden: "PROTECTED" })],
    };
    await openEditor();

    expect(
        screen.getByText(
            "Hidden now, because its link has a password, an end date or a limit",
        ),
    ).toBeVisible();
    expect(preview().getByText("Trip")).toBeInTheDocument();
    expect(preview().queryByText("Recipes")).not.toBeInTheDocument();
});

test("moves a thing", async () => {
    profile = { ...emptyProfile, things: [thing("Trip"), thing("Recipes")] };
    const user = await openEditor();

    await user.click(screen.getByRole("button", { name: "Move Recipes up" }));

    await waitFor(() =>
        expect(profile.things.map(({ id }) => id)).toEqual(["Recipes", "Trip"]),
    );
});
