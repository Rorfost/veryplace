import { useState } from "react";
import { PageSection } from "@/components/page-section";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { countOf } from "@/lib/count-of";
import { useSaveDeveloperMode } from "../mutations";
import { useAccount } from "../session/login-watcher";

/** Like on an Android phone. Nobody taps this often by mistake. */
const TAPS_NEEDED = 7;

/** After so many taps, we say that something is here. */
const TAPS_BEFORE_THE_HINT = 3;

/** The version, and behind it the way to developer mode. */
export function AboutSection() {
    const { isDeveloper, isAdmin } = useAccount();
    const save = useSaveDeveloperMode();
    const [taps, setTaps] = useState(0);
    const tapsLeft = TAPS_NEEDED - taps;

    function tap() {
        if (isDeveloper || save.isPending) {
            return;
        }

        if (tapsLeft > 1) {
            setTaps(taps + 1);
            return;
        }

        setTaps(0);
        save.mutate(true, { onError: showProblem });
    }

    return (
        <PageSection
            id="about"
            title="About"
            help="VeryPlace is open source, and anybody can read how it works. Developers tap the version a few times."
        >
            <div className="flex flex-col items-start gap-4">
                <button
                    type="button"
                    onClick={tap}
                    // A quick second tap must not mark the words.
                    className="-mx-2 flex min-h-control touch-manipulation items-center rounded-md px-2 text-left select-none focus-visible:outline-2 focus-visible:outline-ring"
                >
                    <span>
                        Version{" "}
                        <span translate="no" className="tabular-nums">
                            {process.env.APP_VERSION}
                        </span>
                    </span>
                </button>

                <p role="status" className="empty:hidden">
                    {isDeveloper
                        ? "You are a developer. Welcome behind the scenes!"
                        : taps >= TAPS_BEFORE_THE_HINT
                          ? `${countOf(tapsLeft, "more tap")}, and you are a developer.`
                          : ""}
                </p>

                {isDeveloper && (
                    <div className="flex flex-wrap gap-3">
                        <ButtonLink href="/developers/start">
                            Open developer mode
                        </ButtonLink>
                        {/* For the admin, it is always on. */}
                        {!isAdmin && (
                            <Button
                                variant="outline"
                                loading={save.isPending}
                                onClick={() =>
                                    save.mutate(false, {
                                        onError: showProblem,
                                    })
                                }
                            >
                                Turn it off
                            </Button>
                        )}
                    </div>
                )}
            </div>
        </PageSection>
    );
}
