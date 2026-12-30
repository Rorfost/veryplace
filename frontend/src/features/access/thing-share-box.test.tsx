import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import {
    backend,
    installAccessApp,
    openAccessPage,
    personOf,
} from "@/test/access-app";
import { ThingShareBox } from "./thing-share-box";

vi.mock("next/link", () => import("@/test/next-link"));

installAccessApp();

const copySwitch = () =>
    screen.findByRole("switch", { name: "People can save a copy" });

test("the owner of a shared thing can turn off copies", async () => {
    backend.access.people = [personOf("Mia")];
    openAccessPage(
        <ThingShareBox
            thing={{ kind: "NOTE", itemId: "n1" }}
            kind="note"
            share={null}
            actions={{ change: vi.fn() }}
        />,
    );

    expect(await copySwitch()).toBeChecked();
    await userEvent.setup().click(await copySwitch());

    await waitFor(() => expect(backend.access.canBeCopied).toBe(false));
    expect(await copySwitch()).not.toBeChecked();
});
