import { ServerStatus } from "@/features/server-status/server-status";
import { SystemHeading, systemSections } from "./system-heading";

export function ServerScreen() {
    return (
        <>
            <SystemHeading />
            <div className={systemSections}>
                <ServerStatus area="admin" />
            </div>
        </>
    );
}
