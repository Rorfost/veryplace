/*
 * Next.js and TanStack Query keep pages and data in memory. When another user starts, or nobody is
 * logged in anymore, the browser must forget all of it. Only a complete load of the page does that.
 */

export function openFreshPage(address: string) {
    window.location.assign(address);
}

export function reloadPage() {
    window.location.reload();
}
