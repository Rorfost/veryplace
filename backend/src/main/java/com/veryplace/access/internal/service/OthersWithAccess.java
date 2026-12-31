package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessPerson;
import java.util.List;
import java.util.UUID;

/** @param people only the ones with an account */
public record OthersWithAccess(UUID ownerId, List<AccessPerson> people) {}
