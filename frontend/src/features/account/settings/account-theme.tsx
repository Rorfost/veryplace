"use client";

import { useEffect } from "react";
import { useQueryClient } from "@tanstack/react-query";
import {
    onThemeChoice,
    readUnsavedTheme,
    takeThemeOfAccount,
} from "@/lib/theme";
import { SAVE_THEME_KEY, useSaveTheme } from "../mutations";
import { useSettings } from "../queries";

/**
 * Shows nothing. Gives the browser and the account the same theme. The last choice of the user
 * counts, also one from before the login or from a moment without internet.
 */
export function AccountTheme() {
    const queryClient = useQueryClient();
    const { data: settings, dataUpdatedAt } = useSettings();
    const { mutate: saveTheme } = useSaveTheme();

    useEffect(() => onThemeChoice((theme) => saveTheme(theme)), [saveTheme]);

    // Runs after every answer, also when it is the same as the last one, so a choice that could not
    // be saved gets another try.
    useEffect(() => {
        const isSaving =
            queryClient.isMutating({ mutationKey: SAVE_THEME_KEY }) > 0;

        if (!settings || isSaving) {
            return;
        }

        const unsavedTheme = readUnsavedTheme();

        if (unsavedTheme) {
            saveTheme(unsavedTheme);
        } else if (settings.theme) {
            takeThemeOfAccount(settings.theme);
        }
    }, [settings, dataUpdatedAt, queryClient, saveTheme]);

    return null;
}
