/*
 * Next.js and TanStack Query keep pages and data in memory. When another user starts, or nobody is
 * logged in anymore, the browser must forget all of it. Only a complete load of the page does that.
 */

export function openFreshPage(address: string) {
    window.location.assign(address);
}

/** Opens another website. The Back button skips our page, because it was only a step on the way. */
export function leaveTo(address: string) {
    window.location.replace(address);
}

export function reloadPage() {
    window.location.reload();
}
