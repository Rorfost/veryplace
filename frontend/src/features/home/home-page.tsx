import { ClosingSection } from "./closing-section";
import { FindSection } from "./find/find-section";
import { Hero } from "./hero/hero";
import { HomeFooter } from "./home-footer";
import { HomeHeader } from "./home-header";
import { PrivacySection } from "./privacy-section";
import { SaveSection } from "./save/save-section";
import { ShareSection } from "./share/share-section";

/**
 * The first page for everyone who has no account yet. Most sizes use "cqw", which is 1% of the
 * width of the "@container" below, so the whole page grows with the window.
 */
export function HomePage() {
    return (
        <>
            <HomeHeader />

            <div className="@container">
                <main>
                    <Hero />
                    <SaveSection />
                    <FindSection />
                    <ShareSection />
                    <PrivacySection />
                    <ClosingSection />
                </main>

                <HomeFooter />
            </div>
        </>
    );
}
