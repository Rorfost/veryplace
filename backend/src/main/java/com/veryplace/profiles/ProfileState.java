package com.veryplace.profiles;

import com.veryplace.sharing.BlockReason;

/**
 * @param isPublic everybody can open the profile now
 * @param showsPhoto the photo is on the public profile
 * @param blockReason empty when VeryPlace did not stop the profile
 */
public record ProfileState(boolean isPublic, boolean showsPhoto, BlockReason blockReason) {

    public static final ProfileState PRIVATE = new ProfileState(false, false, null);
}
