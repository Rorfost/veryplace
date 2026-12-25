import { expect, test, vi } from "vitest";
import { openAnotherTab } from "@/test/open-another-tab";
import {
    onLogoutInAnotherTab,
    tellOtherTabsAboutLogout,
} from "./logout-signal";

test("tells every other tab, but not the tab of the logout", async () => {
    const otherTab = await openAnotherTab();
    const inThisTab = vi.fn();
    const inOtherTab = vi.fn();
    const stops = [
        onLogoutInAnotherTab(inThisTab),
        otherTab.onLogoutInAnotherTab(inOtherTab),
    ];

    tellOtherTabsAboutLogout();

    // This tab started to listen first, so it would know by now.
    await vi.waitFor(() => expect(inOtherTab).toHaveBeenCalledOnce());
    expect(inThisTab).not.toHaveBeenCalled();

    stops.forEach((stop) => stop());
});
