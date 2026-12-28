package com.veryplace.account.internal.photo;

/** @param url where the photo is, for example "/api/v1/profile-photos/0b9c…". It changes with every new photo */
record PhotoResponse(String url) {}
