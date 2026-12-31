/** What is the same for most accounts in the tests. */
export const usualAccount = {
    photoUrl: null as string | null,
    photosEnabled: true,
    hasGooglePhoto: false,
    isAdmin: false,
    isDeveloper: false,
};

/** The user in many tests. */
export const asha = {
    id: "1",
    name: "Asha Rao",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};
