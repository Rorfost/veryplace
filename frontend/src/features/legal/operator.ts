/**
 * Who runs this website. The law asks for it, and only that person can fill it in. The real site
 * cannot be built without these values (see "next.config.ts").
 */
export const operator = {
    name: process.env.OPERATOR_NAME || "[OPERATOR_NAME is missing]",
    country: process.env.OPERATOR_COUNTRY || "[OPERATOR_COUNTRY is missing]",
    email: process.env.CONTACT_EMAIL || "[CONTACT_EMAIL is missing]",
};
