package com.veryplace.account;

import java.util.UUID;

/** Who may see the profile photo of somebody else. The module {@code access} knows it, because it knows who shares with whom. */
public interface PhotoViewers {

    boolean canSeePhotoOf(UUID viewerId, UUID otherId);
}
