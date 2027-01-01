import { SkipLink } from "@/components/skip-link";
import { ClosingSection } from "./closing-section";
import { DaySection } from "./day-section";
import { FindSection } from "./find/find-section";
import { Hero } from "./hero/hero";
import { HomeFooter } from "./home-footer";
import { HomeHeader } from "./home-header";
import { OverviewSection } from "./overview-section";
import { PrivacySection } from "./privacy-section";
import { SaveSection } from "./save/save-section";
import { ShareSection } from "./share/share-section";
import { TogetherSection } from "./together/together-section";

type HomePageProps = {
    // Not awaited here, because only a few small parts of the page need the answers.
    isLoggedIn: Promise<boolean>;
    /** If a visitor can share something without an account. */
    isGuestSharingOn: Promise<boolean>;
};

/** The first page for everyone who has no account yet. */
export function HomePage({ isLoggedIn, isGuestSharingOn }: HomePageProps) {
    return (
        <>
            <SkipLink />

            <HomeHeader isLoggedIn={isLoggedIn} />

            {/* SkipLink moves the focus to here. */}
            <main id="page" tabIndex={-1} data-roomy className="outline-none">
                <Hero
                    isLoggedIn={isLoggedIn}
                    isGuestSharingOn={isGuestSharingOn}
                />
                <OverviewSection />
                <TogetherSection />
                <SaveSection />
                <FindSection />
                <ShareSection />
                <DaySection />
                <PrivacySection />
                <ClosingSection />
            </main>

            <HomeFooter isGuestSharingOn={isGuestSharingOn} />
        </>
    );
}
