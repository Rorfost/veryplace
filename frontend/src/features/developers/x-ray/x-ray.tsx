"use client";

import dynamic from "next/dynamic";
import { useAccount } from "@/features/account/session/login-watcher";
import { useIsXRayOn } from "./x-ray-switch";

/** Almost nobody uses it, so the browser loads it only when it is on. */
const XRayPanel = dynamic(() => import("./x-ray-panel"), { ssr: false });

/** For every page after the login. */
export function XRay() {
    const { isDeveloper } = useAccount();
    const isOn = useIsXRayOn();

    return isDeveloper && isOn ? <XRayPanel /> : null;
}
