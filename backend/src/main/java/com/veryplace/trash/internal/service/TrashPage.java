package com.veryplace.trash.internal.service;

import com.veryplace.trash.TrashPosition;
import com.veryplace.trash.TrashedItem;
import java.util.List;

/** @param next {@code null} on the last page */
public record TrashPage(List<TrashedItem> items, TrashPosition next) {}
