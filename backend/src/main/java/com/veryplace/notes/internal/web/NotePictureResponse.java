package com.veryplace.notes.internal.web;

import com.veryplace.files.SavedPicture;
import java.util.UUID;

/** @param pictureId put it into the text of the note, as a part of the type "picture" */
record NotePictureResponse(UUID pictureId, int width, int height) {

    static NotePictureResponse from(SavedPicture picture) {
        return new NotePictureResponse(picture.id(), picture.width(), picture.height());
    }
}
