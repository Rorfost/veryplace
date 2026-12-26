package com.veryplace.files.internal.scan;

/** Nobody knows if the file is harmful. The message is safe to log. */
class VirusScannerException extends RuntimeException {

    VirusScannerException(String message) {
        super(message);
    }
}
