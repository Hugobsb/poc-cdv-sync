package com.poccdvsync.p2plock;

import java.io.*;
import java.nio.file.*;

public class FileHandler {
    private final Path filePath;

    public FileHandler(String fileName) {
        // Get a platform-independent absolute path near where the JAR is running
        this.filePath = Paths.get(System.getProperty("user.dir"), fileName).toAbsolutePath();
        System.out.println("File path resolved to: " + filePath);
    }

    public synchronized boolean exists() {
        return Files.exists(filePath);
    }

    public synchronized String getFullPath() {
        return filePath.toString();
    }

    public synchronized void write(String content) throws IOException {
        if (Files.notExists(filePath)) {
            return;
        }

        Files.writeString(filePath, content + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public synchronized String read() throws IOException {
        if (Files.notExists(filePath)) {
            return "(file not found)";
        }

        return Files.readString(filePath);
    }
}
