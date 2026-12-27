package com.veryplace.admin.internal.users;

import com.veryplace.account.UserDetails;
import com.veryplace.files.UserFileNumbers;
import com.veryplace.sharing.UserSharingNumbers;
import java.util.List;

/**
 * Everything that the admin may know about one user: the account and numbers. Never add the title or the content of
 * something private here, and also not the name of a file.
 *
 * @param devices where the user is logged in now
 */
record UserDetailsResponse(
        UserDetails account, List<UserDeviceResponse> devices, UserSharingNumbers sharing, UserFileNumbers files) {}
