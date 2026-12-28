import { deviceTimeZone } from "@/lib/time-zones";
import { useSettings } from "../queries";

/** Where the user is, such as "Asia/Kolkata". Until the account knows it, the device does. */
export const useTimeZone = () =>
    useSettings().data?.timeZone ?? deviceTimeZone();
