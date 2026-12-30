/** Such as "23 January 2027", in the time zone of the user. */
export function toLongDate(date: string) {
    return new Date(date).toLocaleDateString("en-GB", { dateStyle: "long" });
}

/** Such as "Friday, 23 January 2027 at 18:00", in the time zone of the user. */
export function toDateAndTime(date: string) {
    const moment = new Date(date);
    const day = moment.toLocaleDateString("en-GB", { dateStyle: "full" });
    const time = moment.toLocaleTimeString("en-GB", { timeStyle: "short" });

    return `${day} at ${time}`;
}
