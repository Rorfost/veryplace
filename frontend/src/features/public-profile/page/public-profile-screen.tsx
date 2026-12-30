import Link from "next/link";
import { ReportButton } from "@/features/sharing/report/report-button";
import { ProfileView } from "../profile-view";
import type { PublicProfile } from "../queries";

/** The page that everybody can open at /u/username. */
export function PublicProfileScreen({ profile }: { profile: PublicProfile }) {
    return (
        <div className="flex w-full max-w-xl flex-1 flex-col pt-4 lg:pt-8">
            <ProfileView profile={profile} />

            <footer className="mt-auto flex flex-col items-start pt-16 text-sm text-muted-foreground">
                <p className="max-w-prose text-pretty">
                    @{profile.username} made this page. VeryPlace did not check
                    who this person is.{" "}
                    <Link
                        href="/signup"
                        className="rounded-sm text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                    >
                        Make your own page
                    </Link>
                </p>
                <ReportButton what="profile" className="mt-2 -ml-3" />
            </footer>
        </div>
    );
}
