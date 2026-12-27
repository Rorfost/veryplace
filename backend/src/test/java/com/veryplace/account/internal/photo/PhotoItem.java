package com.veryplace.account.internal.photo;

import com.veryplace.common.TestPictures;
import com.veryplace.ownership.PrivateItem;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class PhotoItem implements PrivateItem {

    private final PhotoService photos;

    PhotoItem(PhotoService photos) {
        this.photos = photos;
    }

    @Override
    public String address() {
        return "/api/v1/profile-photos/{photoId}";
    }

    @Override
    public String create(UUID ownerId) {
        return photos.save(ownerId, new ByteArrayInputStream(TestPictures.draw("png", 64, 64, Color.BLUE)));
    }
}
