/** Such as ".jpg", or nothing for a name such as "README" or ".env". */
export function endingOf(name: string) {
    return /.(\.[^.\s]{1,10})$/.exec(name)?.[1].toLowerCase();
}
