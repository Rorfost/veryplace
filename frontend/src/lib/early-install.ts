/** Chrome, Edge and Samsung Internet send it when they can install the website. Safari and Firefox never do. */
export interface InstallOffer extends Event {
    /** Opens the window of the browser. Each offer works only one time, and only after a click. */
    prompt(): Promise<unknown>;
}

declare global {
    interface Window {
        installOffer?: InstallOffer;
    }
}

/** Our own event. It says that "window.installOffer" has changed. */
export const INSTALL_CHANGE = "veryplace-install-change";

/**
 * Runs in the <head>. The browser sends its offer only one time, maybe before our code is loaded or on
 * a page before the download page. So we keep it until somebody wants it.
 */
export const keepInstallOfferScript = `
addEventListener("beforeinstallprompt", (event) => {
    event.preventDefault();
    window.installOffer = event;
    dispatchEvent(new Event("${INSTALL_CHANGE}"));
});
`;
