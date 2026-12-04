package com.server.TIMS.library.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LibraryAutomation {
    private final LibraryService library;

    public LibraryAutomation(LibraryService library) {
        this.library = library;
    }

    @Scheduled(fixedDelayString = "${app.library.poll-interval-ms:60000}")
    public void processCirculationAutomation() {
        library.processAutomation();
    }
}
