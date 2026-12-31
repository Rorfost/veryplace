import { showProblem } from "@/components/show-problem";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { useChangeProfile } from "../mutations";
import type { MyProfile } from "../queries";
import { EditorSection } from "./editor-section";

/** How the page looks. A click changes it at once. */
export function LookSection({
    profile: { layout, thingsFirst },
}: {
    profile: MyProfile;
}) {
    const change = useChangeProfile();
    // The new choice shows before the answer comes.
    const next = change.isPending ? change.variables : {};

    return (
        <EditorSection
            title="Look"
            help="How visitors see what you share. The page follows their light or dark theme."
        >
            <div className="flex flex-col gap-6">
                <div>
                    <p className="mb-2 font-medium">Show things as</p>
                    <ChoiceGroup
                        aria-label="Show things as"
                        options={[
                            { value: "LIST", label: "List" },
                            { value: "CARDS", label: "Cards" },
                        ]}
                        value={next.layout ?? layout}
                        onValueChange={(layout) =>
                            change.mutate({ layout }, { onError: showProblem })
                        }
                    />
                </div>

                <div>
                    <p className="mb-2 font-medium">What comes first</p>
                    <ChoiceGroup
                        aria-label="What comes first"
                        options={[
                            { value: "links", label: "Links" },
                            { value: "things", label: "What I share" },
                        ]}
                        value={
                            (next.thingsFirst ?? thingsFirst)
                                ? "things"
                                : "links"
                        }
                        onValueChange={(first) =>
                            change.mutate(
                                { thingsFirst: first === "things" },
                                { onError: showProblem },
                            )
                        }
                    />
                </div>
            </div>
        </EditorSection>
    );
}
