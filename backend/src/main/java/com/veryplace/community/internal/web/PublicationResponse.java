package com.veryplace.community.internal.web;

import com.veryplace.community.internal.service.Publication;
import com.veryplace.community.internal.service.Publication.Missing;
import java.util.List;

/**
 * @param isPublished the owner wants everybody to find it
 * @param missing what must change first. While something is missing, a published collection is hidden
 * @param thanks how many people said thank you
 * @param saves how many people saved an own copy, also without Discover
 */
record PublicationResponse(boolean isPublished, List<Missing> missing, int thanks, int saves) {

    static PublicationResponse from(Publication publication) {
        return new PublicationResponse(
                publication.isPublished(),
                publication.missing(),
                publication.numbers().thanks(),
                publication.numbers().saves());
    }
}
