package com.veryplace.admin.internal.users;

import com.veryplace.account.UserDetails;
import com.veryplace.bookmarks.UserBookmarkNumbers;
import com.veryplace.files.UserFileNumbers;
import com.veryplace.notes.UserNoteNumbers;
import com.veryplace.sharing.UserSharingNumbers;
import com.veryplace.tasks.UserTaskNumbers;
import java.util.List;

/**
 * Everything that the admin may know about one user: the account and numbers. Never add the title or the content of
 * something private here, and also not the name of a file.
 *
 * @param profile if everybody can see the profile, and the photo on it
 * @param devices where the user is logged in now
 * @param possibleActions what the admin can do now. Empty for the own account of the admin
 */
record UserDetailsResponse(
        UserDetails account,
        UserProfileResponse profile,
        List<UserDeviceResponse> devices,
        UserSharingNumbers sharing,
        UserFileNumbers files,
        UserNoteNumbers notes,
        UserTaskNumbers tasks,
        UserBookmarkNumbers bookmarks,
        List<UserAction> possibleActions) {}
