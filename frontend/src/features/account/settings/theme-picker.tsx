import { useMutationState } from "@tanstack/react-query";
import { cn } from "cn";
import { CircleCheckIcon } from "lucide-react";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { chooseTheme, type Theme, useTheme } from "@/lib/theme";
import { SAVE_THEME_KEY } from "../mutations";
import { useAccount } from "../session/login-watcher";
import { SettingsSection } from "./settings-section";
import { ThemePicture } from "./theme-picture";

/** CSS shows the marks, so the right theme has them before our code is loaded. */
const themes: { theme: Theme; name: string; mark: string }[] = [
    { theme: "light", name: "Light", mark: "dark:hidden" },
    { theme: "dark", name: "Dark", mark: "not-dark:hidden" },
];

/** Two pictures of the app. A click changes the page at once, and "AccountTheme" saves it. */
export function ThemePicker() {
    const current = useTheme();
    const { name: userName } = useAccount();

    return (
        <SettingsSection
            title="Theme"
            help={
                <>
                    <span className="in-data-theme:hidden">
                        Until you choose, VeryPlace uses the theme of your
                        device.
                    </span>{" "}
                    Your choice counts on all your devices.
                </>
            }
        >
            <fieldset className="grid max-w-xl grid-cols-2 gap-4 sm:gap-6">
                <legend className="sr-only">Theme</legend>

                {themes.map(({ theme, name, mark }) => (
                    <label
                        key={theme}
                        className="group cursor-pointer rounded-xl outline-offset-6 outline-ring has-focus-visible:outline-2"
                    >
                        <input
                            type="radio"
                            name="theme"
                            checked={current === theme}
                            readOnly
                            // Not "onChange", so the user can also keep the theme of the device.
                            onClick={() => chooseTheme(theme)}
                            className="sr-only"
                        />

                        <span className="relative block">
                            <ThemePicture theme={theme} userName={userName} />
                            <span
                                className={cn(
                                    "absolute -inset-0.5 rounded-[1rem] border-3 border-primary",
                                    mark,
                                )}
                            />
                        </span>

                        <span className="mt-3 flex min-h-6 items-center justify-between gap-2 font-medium">
                            {name}
                            <CircleCheckIcon
                                aria-hidden="true"
                                className={cn("size-5 text-primary", mark)}
                            />
                        </span>
                    </label>
                ))}
            </fieldset>

            <NotSavedYet />
        </SettingsSection>
    );
}

/** The page already has the new theme, so the user cannot see that the account does not. */
function NotSavedYet() {
    const lastStatus = useMutationState({
        filters: { mutationKey: SAVE_THEME_KEY },
        select: (mutation) => mutation.state.status,
    }).at(-1);

    if (lastStatus !== "error") {
        return null;
    }

    return (
        <Alert variant="warning" className="mt-8 motion-safe:animate-appear">
            <AlertTitle>Not saved in your account yet</AlertTitle>
            <AlertDescription>
                This device already uses the theme. Your other devices get it
                when we can reach your account again.
            </AlertDescription>
        </Alert>
    );
}
