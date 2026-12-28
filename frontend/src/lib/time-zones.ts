/** Some browsers still use the old names of these places. */
const NEW_NAMES: Record<string, string> = {
    "Asia/Calcutta": "Asia/Kolkata",
    "Asia/Katmandu": "Asia/Kathmandu",
    "Asia/Rangoon": "Asia/Yangon",
    "Asia/Saigon": "Asia/Ho_Chi_Minh",
    "Europe/Kiev": "Europe/Kyiv",
};

const toNewName = (timeZone: string) => NEW_NAMES[timeZone] ?? timeZone;

/** Where this device is, such as "Asia/Kolkata". */
export const deviceTimeZone = () =>
    toNewName(new Intl.DateTimeFormat().resolvedOptions().timeZone ?? "UTC");

/** All time zones that the browser knows, from A to Z. */
export const allTimeZones = () =>
    [...Intl.supportedValuesOf("timeZone").map(toNewName), "UTC"].filter(
        (timeZone, index, all) => all.indexOf(timeZone) === index,
    );

/** Such as "Ho Chi Minh" and "Asia". */
export function placeOf(timeZone: string) {
    const [region, ...places] = timeZone.replaceAll("_", " ").split("/");

    return places.length > 0
        ? { city: places.at(-1)!, region }
        : { city: region, region: "" };
}

/** Such as "GMT+5:30". Many places change it in summer. */
export function offsetOf(timeZone: string, now: number) {
    const parts = new Intl.DateTimeFormat("en-GB", {
        timeZone,
        timeZoneName: "shortOffset",
    }).formatToParts(now);

    return parts.find(({ type }) => type === "timeZoneName")!.value;
}
