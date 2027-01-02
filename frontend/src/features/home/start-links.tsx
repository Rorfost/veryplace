import { DownloadIcon } from "lucide-react";
import { ButtonLink } from "@/components/ui/button-link";

/** The two ways to begin, at the top and at the end of the home page. */
export function StartLinks() {
    return (
        <div className="mt-8 flex flex-wrap gap-3">
            <ButtonLink href="/signup" size="lg" className="max-sm:w-full">
                Get started
            </ButtonLink>
            {/* Loading it in advance would make this page slower for everybody. */}
            <ButtonLink
                href="/download"
                prefetch={false}
                variant="outline"
                size="lg"
                className="max-sm:w-full"
            >
                <DownloadIcon aria-hidden="true" />
                Get the app
            </ButtonLink>
        </div>
    );
}
