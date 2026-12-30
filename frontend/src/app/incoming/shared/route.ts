/**
 * The "Share" menu of a phone sends a form to this address (see "manifest.ts"). We save nothing
 * here and need no login. The words go on after "#", so they are in no log of a server.
 *
 * Another website could send this form too. That only opens a filled page, and nothing is saved
 * before the user clicks.
 */
export async function POST(request: Request) {
    const sent = await readForm(request);

    return new Response(null, {
        status: 303,
        headers: {
            Location: `/incoming#${sent}`,
            "Cache-Control": "no-store",
        },
    });
}

/** Longer addresses do not work in every browser. */
const MAX_LENGTH = 5000;

async function readForm(request: Request) {
    const found = new URLSearchParams();

    try {
        const form = await request.formData();

        for (const [field, name] of [
            ["url", "address"],
            ["title", "title"],
            ["text", "text"],
        ]) {
            const value = form.get(field);

            if (typeof value === "string" && value.trim()) {
                found.set(name, value.trim().slice(0, MAX_LENGTH));
            }
        }
    } catch {
        // Not a form. Then the page says how sharing works.
    }

    return found;
}
