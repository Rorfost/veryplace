package com.veryplace.profiles;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The same answer when nobody has the username, and when the page is off or stopped. So nobody learns which one it is. */
public class ProfileNotFoundException extends ApiException {

    public ProfileNotFoundException() {
        super(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "There is no profile with this name.");
    }
}
