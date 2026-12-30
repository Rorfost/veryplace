package com.veryplace.files;

import java.util.UUID;

/** @param width in pixels, like the height. So a page can keep the place free until the picture is there */
public record SavedPicture(UUID id, int width, int height) {}
