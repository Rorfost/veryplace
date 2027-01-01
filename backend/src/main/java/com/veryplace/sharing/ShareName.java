package com.veryplace.sharing;

import com.veryplace.common.UserInput;
import java.util.Locale;

/** The rules for the name that a user chooses, such as "my-guide" in the link /s/raj/my-guide. */
public final class ShareName {

    /** The database has the same rule. */
    public static final String FORMAT = "^[a-z0-9]([a-z0-9_-]{0,48}[a-z0-9])?$";

    public static final String FORMAT_MESSAGE =
            "must have 1 to 50 letters, numbers, - or _, and start and end with a letter or number";

    private ShareName() {}

    public static String clean(String typed) {
        return UserInput.removeSpacesAround(typed).toLowerCase(Locale.ROOT);
    }
}
