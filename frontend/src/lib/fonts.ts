import { Bricolage_Grotesque, Figtree } from "next/font/google";

const bricolage = Bricolage_Grotesque({
    variable: "--font-bricolage",
    subsets: ["latin"],
    // Large headings get narrower letters with finer details. Browsers do this by themselves.
    axes: ["opsz"],
});

const figtree = Figtree({
    variable: "--font-figtree",
    subsets: ["latin"],
});

/** For the <html> of a page. "globals.css" uses the names of these two fonts. */
export const fontClasses = `${bricolage.variable} ${figtree.variable}`;
