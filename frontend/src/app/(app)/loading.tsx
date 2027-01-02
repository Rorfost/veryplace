import { OpeningLogo } from "@/components/opening-logo";

/** While a private page loads. It waits a moment, so nothing flashes when the page opens fast. */
export default function PrivatePageLoading() {
    return (
        <div className="m-auto animate-appear [animation-delay:0.3s] motion-reduce:[animation-duration:1ms]">
            <OpeningLogo className="h-14" label="Opening the page…" />
        </div>
    );
}
