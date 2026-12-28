/** True for the page itself and for every page inside it, such as "/notes/1" in "/notes". */
export function isInsidePage(address: string, page: string) {
    return address === page || address.startsWith(`${page}/`);
}
