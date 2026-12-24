import { ClosingSection } from "./closing-section";
import { FindSection } from "./find/find-section";
import { Hero } from "./hero/hero";
import { HomeFooter } from "./home-footer";
import { HomeHeader } from "./home-header";
import { PrivacySection } from "./privacy-section";
import { SaveSection } from "./save/save-section";
import { ShareSection } from "./share/share-section";

type HomePageProps = {
    /** Not awaited here, because only the buttons in the header and the menu need the answer. */
    isLoggedIn: Promise<boolean>;
};

/**
 * The first page for everyone who has no account yet. Most sizes use "cqw", which is 1% of the
 * width of the "@container" below, so the whole page grows with the window.
 */
export function HomePage({ isLoggedIn }: HomePageProps) {
    return (
        <>
            <HomeHeader isLoggedIn={isLoggedIn} />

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
