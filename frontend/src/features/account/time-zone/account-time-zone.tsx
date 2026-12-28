"use client";

import { useEffect } from "react";
import { deviceTimeZone } from "@/lib/time-zones";
import { useSaveTimeZone } from "../mutations";
import { useSettings } from "../queries";

/**
 * Shows nothing. A new account does not know where its user is, so the first device tells it. From
 * then on, only the user changes it, in the settings.
 */
export function AccountTimeZone() {
    const { data: settings } = useSettings();
    const { mutate: save, isIdle } = useSaveTimeZone();

    const isUnknown = settings?.timeZone === null;

    useEffect(() => {
        // Only one try. The next visit is the next one.
        if (isUnknown && isIdle) {
            save(deviceTimeZone());
        }
    }, [isUnknown, isIdle, save]);

    return null;
}
