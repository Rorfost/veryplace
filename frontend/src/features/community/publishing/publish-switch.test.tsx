import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { PublishSwitch } from "./publish-switch";
import type { Publication } from "./queries";

vi.mock("next/link", () => import("@/test/next-link"));

let publication: Publication;

beforeEach(() => {
    publication = { isPublished: false, missing: [], thanks: 0, saves: 0 };
    document.cookie = "XSRF-TOKEN=token; path=/";

    vi.stubGlobal(
        "fetch",
        vi.fn(async (_address: string, { method }: RequestInit) => {
            if (method === "PUT" || method === "DELETE") {
                publication = { ...publication, isPublished: method === "PUT" };
            }

            return Response.json(publication);
        }),
    );
});

const open = () =>
    render(<PublishSwitch collectionId="c1" />, { wrapper: QueryProvider });

const control = () => screen.findByRole("switch", { name: /Public on/ });

test("one switch makes a collection public, and private again", async () => {
    const user = userEvent.setup();
    open();

    await user.click(await control());
    await waitFor(() => expect(publication.isPublished).toBe(true));
    expect(await screen.findByText(/0 thank yous/)).toBeVisible();

    await user.click(await control());
    await waitFor(() => expect(publication.isPublished).toBe(false));
});

test("says what is missing, and leads there", async () => {
    publication.missing = ["PROFILE"];
    open();

    expect(await control()).toBeDisabled();
    expect(
        screen.getByRole("link", { name: "Make your profile public" }),
    ).toHaveAttribute("href", "/profile");
});

test("a public collection without a good link is hidden, and can still be turned off", async () => {
    publication = { ...publication, isPublished: true, missing: ["LINK"] };
    const user = userEvent.setup();
    open();

    expect(await screen.findByText(/^Hidden now\./)).toBeVisible();
    await user.click(await control());
    await waitFor(() => expect(publication.isPublished).toBe(false));
});
