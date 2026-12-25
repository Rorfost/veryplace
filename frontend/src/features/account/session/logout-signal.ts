const CHANNEL = "veryplace-logout";

/** The browser also gives a message back to the tab that sent it. This is how the tab knows it. */
const THIS_TAB = Math.random();

/** After a logout on a shared computer, no other tab may still show something private. */
export function tellOtherTabsAboutLogout() {
    const channel = new BroadcastChannel(CHANNEL);

    channel.postMessage(THIS_TAB);
    channel.close();
}

/** Returns a function that stops listening. */
export function onLogoutInAnotherTab(listener: () => void) {
    const channel = new BroadcastChannel(CHANNEL);

    channel.onmessage = ({ data: sender }) => {
        if (sender !== THIS_TAB) {
            listener();
        }
    };

    return () => channel.close();
}
