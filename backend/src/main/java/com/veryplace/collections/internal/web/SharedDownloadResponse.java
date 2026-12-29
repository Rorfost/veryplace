package com.veryplace.collections.internal.web;

/** @param downloadUrl where the browser gets the file. It works for 10 minutes */
record SharedDownloadResponse(String downloadUrl) {}
