package com.veryplace.admin.internal.users;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for a private profile. */
class UserPhotoNotFoundException extends ApiException {

    UserPhotoNotFoundException() {
        super(HttpStatus.NOT_FOUND, "USER_PHOTO_NOT_FOUND", "This user shows no photo in public.");
    }
}
