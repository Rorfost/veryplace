import { Logo } from "@/components/logo";
import { ThemePicker } from "@/components/theme-picker";

export function SiteHeader() {
    return (
        <header className="mx-auto flex w-full max-w-6xl items-center justify-between gap-6 px-5 py-4 sm:px-8 sm:py-6">
            <Logo className="h-6 w-auto sm:h-7" />
            <ThemePicker />
        </header>
    );
}
