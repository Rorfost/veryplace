/** Such as "23 January 2027", in the time zone of the user. */
export function toLongDate(date: string) {
    return new Date(date).toLocaleDateString("en-GB", { dateStyle: "long" });
}
