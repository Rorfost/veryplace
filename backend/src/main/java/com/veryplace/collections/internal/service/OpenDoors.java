package com.veryplace.collections.internal.service;

import java.util.List;

/**
 * Everything of a user that other people can open.
 *
 * @param doors collections, notes and files, the newest first
 * @param people how many different people have access to one of them now
 * @param openLinks how many short links work now
 * @param openTexts how many shared texts work now
 */
public record OpenDoors(List<OpenDoor> doors, int people, int openLinks, int openTexts) {}
