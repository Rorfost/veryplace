/** Such as "Password reset requested" for "PasswordResetRequested" or "password-reset-requested". */
export function toWords(name: string) {
    const words = name
        .replaceAll("-", " ")
        .replace(/(?<=[a-z])(?=[A-Z])/g, " ")
        .toLowerCase();

    return words.charAt(0).toUpperCase() + words.slice(1);
}
