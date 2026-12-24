const CHANNEL = "veryplace-logout";

/** After a logout on a shared computer, no other tab may still show something private. */
export function tellOtherTabsAboutLogout() {
    const channel = new BroadcastChannel(CHANNEL);

    channel.postMessage("logged out");
    channel.close();
}

/** Returns a function that stops listening. */
export function onLogoutInAnotherTab(listener: () => void) {
    const channel = new BroadcastChannel(CHANNEL);
    channel.onmessage = listener;

    return () => channel.close();
}
