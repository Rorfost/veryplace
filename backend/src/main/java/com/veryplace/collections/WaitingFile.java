package com.veryplace.collections;

import java.util.UUID;

public record WaitingFile(UUID id, String name, String contentType, long sizeBytes) {}
