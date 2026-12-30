/** Almost every page asks who has access and what is new. In most tests, nobody shares anything. */
export function answerWithoutAccess(path: string) {
    if (path === "/shared-with-me/new") {
        return Response.json({ count: 0 });
    }

    if (path.startsWith("/access/")) {
        return Response.json({ people: [], isClosed: false, through: [] });
    }
}
