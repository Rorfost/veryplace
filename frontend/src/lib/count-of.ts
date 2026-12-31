/** Such as "1 open" or "1,200 opens". */
export function countOf(count: number, thing: string, things = `${thing}s`) {
    return `${count.toLocaleString("en")} ${count === 1 ? thing : things}`;
}
