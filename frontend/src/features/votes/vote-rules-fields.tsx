import { MoreDetails } from "@/components/more-details";
import { SwitchRow } from "@/components/switch-row";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { Field, FieldDescription, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import type { VoteRules } from "./queries";

export const MAX_QUESTION = 200;

/** The rules as the form has them. The end is in the time of the user, such as "2027-01-31T18:30". */
export type RulesInForm = Omit<VoteRules, "endsAt"> & { endsAt: string };

export const normalRules: RulesInForm = {
    question: "",
    endsAt: "",
    showsNames: true,
    showsResult: "ALWAYS",
    visitorsSeeResult: true,
    onlyPeople: false,
    peopleAddAnswers: false,
};

export const toRules = ({ endsAt, ...rules }: RulesInForm): VoteRules => ({
    ...rules,
    question: rules.question.trim(),
    endsAt: endsAt === "" ? undefined : new Date(endsAt).toISOString(),
});

type VoteRulesFieldsProps = {
    rules: RulesInForm;
    onChange: (rules: RulesInForm) => void;
    /** The things of a collection are the answers, so nobody types one. */
    isAboutThings: boolean;
};

const results: {
    value: VoteRules["showsResult"];
    label: string;
}[] = [
    { value: "ALWAYS", label: "Always" },
    { value: "AFTER_VOTE", label: "After the own vote" },
    { value: "AT_END", label: "At the end" },
];

/** Everything that already has a good value. */
export function VoteRulesFields({
    rules,
    onChange,
    isAboutThings,
}: VoteRulesFieldsProps) {
    const change = (part: Partial<RulesInForm>) =>
        onChange({ ...rules, ...part });

    return (
        <MoreDetails title="More options">
            <div className="flex flex-col gap-5">
                <Field>
                    <FieldLabel>Ends on</FieldLabel>
                    <Input
                        type="datetime-local"
                        value={rules.endsAt}
                        onChange={({ target }) =>
                            change({ endsAt: target.value })
                        }
                        className="max-w-xs"
                    />
                    <FieldDescription>
                        Without a day, it runs until you end it.
                    </FieldDescription>
                </Field>

                <Field>
                    <FieldLabel>Everybody sees the result</FieldLabel>
                    <ChoiceGroup
                        options={results}
                        value={rules.showsResult}
                        onValueChange={(showsResult) => change({ showsResult })}
                    />
                </Field>

                <SwitchRow
                    title="Show names"
                    text={
                        rules.showsNames
                            ? "Everybody who takes part sees who voted for what."
                            : "Nobody sees who voted for what, not even you. Only the numbers stay, and it cannot open again after its end."
                    }
                    isOn={rules.showsNames}
                    onChange={(showsNames) => change({ showsNames })}
                />
                {!isAboutThings && (
                    <SwitchRow
                        title="People can add answers"
                        text="Everybody who can vote can write one more answer."
                        isOn={rules.peopleAddAnswers}
                        onChange={(peopleAddAnswers) =>
                            change({ peopleAddAnswers })
                        }
                    />
                )}
                <SwitchRow
                    title="Only people in your list"
                    text="Somebody who has only the link sees the vote, but cannot take part."
                    isOn={rules.onlyPeople}
                    onChange={(onlyPeople) => change({ onlyPeople })}
                />
                <SwitchRow
                    title="Visitors see the result"
                    text="Also without a login. They never see names."
                    isOn={rules.visitorsSeeResult}
                    onChange={(visitorsSeeResult) =>
                        change({ visitorsSeeResult })
                    }
                />
            </div>
        </MoreDetails>
    );
}
