package com.veryplace.files;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** Every module that puts a picture into something, see {@link PartPictures}. */
public interface PictureUsers {

    /** The ones among these pictures that a thing still needs, also a thing in the trash. */
    Set<UUID> findUsed(Collection<UUID> pictureIds);
}
