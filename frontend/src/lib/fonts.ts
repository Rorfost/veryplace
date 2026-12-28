import { Atkinson_Hyperlegible_Next, Familjen_Grotesk } from "next/font/google";

/** For headings. The name in the logo has the same letters. */
const familjen = Familjen_Grotesk({
    variable: "--font-familjen",
    subsets: ["latin"],
});

/**
 * For everything else. It was made for people who do not see well, so letters that look the same in
 * other fonts are different here, such as l, I and 1. That also helps with links and usernames.
 */
const atkinson = Atkinson_Hyperlegible_Next({
    variable: "--font-atkinson",
    subsets: ["latin"],
});

/** For the <html> of a page. "globals.css" uses the names of these two fonts. */
export const fontClasses = `${familjen.variable} ${atkinson.variable}`;
