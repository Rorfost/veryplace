package com.veryplace.collections.internal.service;

import com.veryplace.collections.WaitingFile;
import com.veryplace.collections.internal.persistence.WaitingThing;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** @param files the names and sizes of the files among the things. The keys are the IDs of the files */
public record WaitingThings(List<WaitingThing> things, Map<UUID, WaitingFile> files) {}
