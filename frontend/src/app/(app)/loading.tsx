import { LoadingIndicator } from "@/components/ui/spinner";

/** While a private page loads. It waits a moment, so nothing flashes when the page opens fast. */
export default function PrivatePageLoading() {
    return (
        <LoadingIndicator className="m-auto animate-appear [animation-delay:0.3s] motion-reduce:[animation-duration:1ms]">
            Opening the page…
        </LoadingIndicator>
    );
}
