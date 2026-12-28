import { useSyncExternalStore } from "react";

/**
 * False on the server and in the first drawing in the browser, because both must look the same.
 * Use it for something that only the browser can know so early, such as an answer that came
 * before this part of the page was ready. Without it, React draws the whole page a second time.
 */
export const useHasStarted = () =>
    useSyncExternalStore(neverChanges, inBrowser, onServer);

const inBrowser = () => true;

const onServer = () => false;

function neverChanges() {
    return () => {};
}
