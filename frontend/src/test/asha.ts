/** For an account in a test that is not about photos. */
export const noPhoto = {
    photoUrl: null as string | null,
    photosEnabled: true,
    hasGooglePhoto: false,
};

/** The user in many tests. */
export const asha = {
    id: "1",
    name: "Asha Rao",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...noPhoto,
};
