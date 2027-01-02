import { websiteAddress } from "@/lib/website-address";

const ADDRESS = "https://veryplace.vercel.app/download";

/** The QR code of ADDRESS. It never changes, so nobody has to load a program that draws it. */
const CODE =
    "M0 0.5h7m1 0h1m1 0h3m3 0h1m1 0h3m1 0h7m-29 1h1m5 0h1m1 0h1m3 0h1m3 0h3m3 0h1m5 0h1m-29 1h1m1 0h3m1 0h1m2 0h5m2 0h1m1 0h1m3 0h1m1 0h3m1 0h1m-29 1h1m1 0h3m1 0h1m1 0h1m1 0h2m3 0h1m1 0h1m4 0h1m1 0h3m1 0h1m-29 1h1m1 0h3m1 0h1m5 0h1m1 0h3m2 0h1m2 0h1m1 0h3m1 0h1m-29 1h1m5 0h1m2 0h3m1 0h1m4 0h2m2 0h1m5 0h1m-29 1h7m1 0h1m1 0h1m1 0h1m1 0h1m1 0h1m1 0h1m1 0h1m1 0h7m-21 1h1m3 0h1m1 0h4m1 0h2m-21 1h1m1 0h2m1 0h3m2 0h1m2 0h1m1 0h3m1 0h2m1 0h1m2 0h1m1 0h2m-29 1h1m1 0h4m3 0h1m3 0h1m2 0h5m1 0h3m3 0h1m-29 1h1m1 0h1m1 0h1m1 0h2m1 0h1m2 0h2m4 0h1m7 0h2m-25 1h3m3 0h1m1 0h1m7 0h2m1 0h1m1 0h1m3 0h1m-29 1h3m2 0h3m3 0h2m1 0h1m2 0h1m5 0h1m1 0h2m-24 1h3m3 0h4m1 0h4m1 0h1m2 0h1m3 0h3m-28 1h1m1 0h1m1 0h2m1 0h2m3 0h1m2 0h1m2 0h1m1 0h1m2 0h1m1 0h3m-29 1h2m1 0h1m4 0h1m3 0h1m1 0h1m1 0h1m2 0h3m2 0h1m2 0h1m-22 1h1m1 0h1m2 0h2m1 0h2m2 0h1m2 0h1m2 0h2m1 0h1m-25 1h3m1 0h2m3 0h1m1 0h2m2 0h1m1 0h1m2 0h1m1 0h3m-28 1h1m1 0h1m1 0h1m1 0h1m2 0h3m1 0h4m1 0h1m2 0h1m1 0h2m1 0h1m-24 1h2m2 0h1m1 0h1m2 0h6m1 0h1m1 0h1m4 0h1m-26 1h1m2 0h3m1 0h1m3 0h3m2 0h2m1 0h7m-19 1h1m1 0h3m3 0h1m3 0h1m3 0h5m-29 1h7m1 0h3m3 0h1m1 0h2m1 0h2m1 0h1m1 0h2m1 0h1m-28 1h1m5 0h1m1 0h2m2 0h4m3 0h2m3 0h2m1 0h2m-29 1h1m1 0h3m1 0h1m2 0h3m5 0h2m1 0h5m1 0h1m-27 1h1m1 0h3m1 0h1m1 0h2m1 0h3m1 0h2m2 0h3m1 0h3m2 0h1m-29 1h1m1 0h3m1 0h1m1 0h6m2 0h3m4 0h1m2 0h1m1 0h1m-29 1h1m5 0h1m2 0h1m1 0h1m1 0h1m1 0h2m3 0h2m3 0h1m1 0h1m-28 1h7m1 0h2m1 0h2m5 0h5m2 0h1m1 0h1";

/** For a visitor at a computer who wants VeryPlace on the phone. */
export function PhoneCode() {
    // A copy of VeryPlace at another address must not send its visitors to ours.
    if (new URL("/download", websiteAddress).href !== ADDRESS) {
        return null;
    }

    return (
        <div className="flex items-center gap-6 pointer-coarse:hidden">
            {/* White in both themes, because many cameras cannot read a light code on a dark page. */}
            <svg
                role="img"
                aria-label="QR code that opens this page"
                viewBox="-3 -3 35 35"
                shapeRendering="crispEdges"
                className="size-32 shrink-0 rounded-xl bg-white stroke-(--vp-ink)"
            >
                <path d={CODE} />
            </svg>
            <div>
                <p className="text-xl font-semibold">And on your phone</p>
                <p className="mt-1 max-w-[22em] text-pretty text-muted-foreground">
                    Point the camera of your phone at the code. It opens this
                    page there.
                </p>
            </div>
        </div>
    );
}
