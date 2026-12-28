/** Lets a part inside "Reveal" come in a little later than the one before it. Give it to "style". */
export function revealDelay(index: number) {
    return { "--reveal-delay": `${index * 90}ms` } as React.CSSProperties;
}
