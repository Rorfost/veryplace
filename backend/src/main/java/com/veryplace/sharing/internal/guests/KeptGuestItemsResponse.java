package com.veryplace.sharing.internal.guests;

import java.util.List;
import java.util.UUID;

/** @param keptIds the items that belong to the account now. The others do not exist any more, or had a wrong key */
record KeptGuestItemsResponse(List<UUID> keptIds) {}
