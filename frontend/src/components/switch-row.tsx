import { useId } from "react";
import { SwitchMark } from "@/components/ui/switch-mark";

type SwitchRowProps = {
    title: string;
    text: string;
    isOn: boolean;
    /** The text then says why. */
    isDisabled?: boolean;
    onChange: (isOn: boolean) => void;
};

/** Something that is on or off, with one sentence that says what it does. */
export function SwitchRow({
    title,
    text,
    isOn,
    isDisabled = false,
    onChange,
}: SwitchRowProps) {
    const id = useId();

    return (
        <button
            type="button"
            role="switch"
            aria-checked={isOn}
            disabled={isDisabled}
            aria-labelledby={`${id}-title`}
            aria-describedby={`${id}-text`}
            onClick={() => onChange(!isOn)}
            className="flex min-h-12 w-full cursor-pointer items-center gap-4 rounded-sm text-left focus-visible:outline-2 disabled:cursor-not-allowed disabled:opacity-60 focus-visible:outline-offset-2 focus-visible:outline-ring"
        >
            <span className="min-w-0 flex-1">
                <span id={`${id}-title`} className="block font-medium">
                    {title}
                </span>
                <span
                    id={`${id}-text`}
                    className="block text-pretty text-muted-foreground"
                >
                    {text}
                </span>
            </span>
            <SwitchMark isOn={isOn} />
        </button>
    );
}
