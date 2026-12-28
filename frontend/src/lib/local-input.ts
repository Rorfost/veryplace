const MINUTE = 60 * 1000;

/** For <input type="datetime-local">, such as "2027-01-31T18:30" in the time zone of the user. */
export function toLocalInput(date: string | number) {
    const moment = new Date(date);
    const local = moment.getTime() - moment.getTimezoneOffset() * MINUTE;

    return new Date(local).toISOString().slice(0, "2027-01-31T18:30".length);
}
