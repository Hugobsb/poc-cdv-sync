package com.poccdvsync.p2plock;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Minimal peer-to-peer party with a transferable single-writer lock.
 */
public class P2PLockApp {

    private static final FileHandler fileHandler = new FileHandler("example.txt");

    private static final ExecutorService pool = Executors.newCachedThreadPool();
    private static volatile Socket hostSocket = null;
    private static volatile boolean isHost = false;
    private static volatile boolean running = true;

    // Writer lock tracking
    private static volatile String currentWriter = null;  // peer ID string
    private static final String peerId = UUID.randomUUID().toString().substring(0, 8);

    public static void main(String[] args) {
        ensureFileExists();
        
        // Configurar shutdown hook para liberar lock na saída
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (currentWriter != null && currentWriter.equals(peerId)) {
                println("Liberando lock automaticamente na saída...");
                send("LOCK_RELEASE " + peerId);
            }
            closeAll();
        }));

        try (Scanner in = new Scanner(System.in)) {
            println("Your peer id: " + peerId);
            println("Type 'host <port>' or 'join <ip> <port>'");

            while (running) {
                print("> ");
                String line = in.nextLine().trim();
                String[] parts = line.split("\\s+");
                if (parts.length == 0) continue;

                switch (parts[0]) {
                    case "help" -> println(
                        "Commands:\n" +
                        "  host <port>          - start hosting a party\n" +
                        "  join <ip> <port>     - join a hosted party\n" +
                        "  requestLock          - request write lock\n" +
                        "  releaseLock          - release write lock\n" +
                        "  write <text>         - write to file (if lock held)\n" +
                        "  read                 - read file\n" +
                        "  whoami               - show your peer id and role\n" +
                        "  exit                 - quit\n"
                    );

                    case "host" -> startHost(Integer.parseInt(parts[1]));
                    case "join" -> joinHost(parts[1], Integer.parseInt(parts[2]));
                    case "requestLock" -> send("LOCK_REQUEST " + peerId);
                    case "releaseLock" -> send("LOCK_RELEASE " + peerId);
                    case "write" -> handleWriteCommand(line);
                    case "read" -> handleReadCommand();
                    case "whoami" -> handleWhoamiCommand();
                    case "exit" -> handleExitCommand();

                    default -> println("Unknown command");
                };
            }
        } catch (NumberFormatException e) {
            printError("Invalid number format: " + e.getMessage());
        }

        pool.shutdownNow();
    }

    // -------------------- Networking --------------------

    private static void startHost(int port) {
        isHost = true;
        println("Hosting party on port " + port + "...");
        pool.submit(() -> {
            try (ServerSocket server = new ServerSocket(port)) {
                while (running) {
                    Socket s = server.accept();
                    pool.submit(() -> handlePeer(s));
                }
            } catch (IOException e) {
                printError("Host error: " + e.getMessage());
            }
        });
    }

    private static void joinHost(String ip, int port) {
        try {
            hostSocket = new Socket(ip, port);
            println("Connected to host.");
            pool.submit(() -> listenToHost(hostSocket));
        } catch (IOException e) {
            printError("Join failed: " + e.getMessage());
        }
    }

    private static void handlePeer(Socket socket) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter w = new PrintWriter(socket.getOutputStream(), true)) {

            String msg;
            while ((msg = r.readLine()) != null && !msg.trim().isEmpty()) {
                if (msg.startsWith("LOCK_REQUEST")) {
                    String requester = msg.split(" ")[1];

                    if (currentWriter != null) {
                        w.println("LOCK_DENIED " + currentWriter);
                        println("Denied lock to " + requester);
                        continue;
                    }

                    currentWriter = requester;

                    w.println("LOCK_GRANTED " + requester);

                    println("Granted lock to " + requester);

                    continue;
                }

                if (msg.startsWith("LOCK_RELEASE")) {
                    String releaser = msg.split(" ")[1];
                    if (!releaser.equals(currentWriter)) {
                        w.println("LOCK_RELEASE_DENIED");
                        continue;
                    }

                    currentWriter = null;

                    w.println("LOCK_RELEASED");

                    println("Lock released by " + releaser);

                    continue;
                }

                w.println("UNKNOWN");
            }
        } catch (IOException e) {
            printError("Peer disconnected: " + e.getMessage());
        }
    }

    private static void listenToHost(Socket socket) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null && !line.trim().isEmpty()) {
                if (line.startsWith("LOCK_GRANTED")) {
                    String id = line.split(" ")[1];
                    if (!id.equals(peerId)) {
                        continue;
                    }

                    currentWriter = peerId;

                    println("You now hold the writer lock.");

                    continue;
                }

                if (line.startsWith("LOCK_DENIED")) {
                    String holder = line.split(" ")[1];
                    println("Lock denied. Current holder: " + holder);

                    continue;
                }

                if (line.startsWith("LOCK_RELEASED")) {
                    currentWriter = null;
                    println("Lock released.");

                    continue;
                }

                println("[Host] " + line);
            }
        } catch (IOException e) {
            printError("Connection closed: " + e.getMessage());
        }
    }

    private static void send(String msg) {
        if (hostSocket == null) {
            println("Not connected to a host.");
            return;
        }
        
        try {
            PrintWriter w = new PrintWriter(hostSocket.getOutputStream(), true);
            w.println(msg);
        } catch (IOException e) {
            printError("Send failed: " + e.getMessage());
        }
    }

    private static void closeAll() {
        try {
            if (hostSocket != null) hostSocket.close();
        } catch (IOException ignored) {}

        println("Goodbye.");
    }

    // -------------------- File helpers --------------------

    private static void ensureFileExists() {
        if (fileHandler.exists()) {
            return;
        }

        try {
            fileHandler.write("Initial content\n");
        } catch (IOException e) {
            printError("Failed to create initial file: " + e.getMessage());
        }
    }

    private static void writeFile(String text) {
        try {
            fileHandler.write(text);
            println("File written successfully.");
        } catch (IOException e) {
            printError("Write failed: " + e.getMessage());
        }
    }

    private static String readFile() {
        try {
            return fileHandler.read();
        } catch (IOException e) {
            return "(error reading file)";
        }
    }

    // -------------------- Command handlers --------------------

    private static void handleWriteCommand(String line) {
        if (!peerId.equals(currentWriter)) {
            println("You are not the current writer.");
            return;
        }

        String text = line.substring("write".length()).trim();

        writeFile(text);
    }

    private static void handleReadCommand() {
        println("File content:\n" + readFile());
    }

    private static void handleWhoamiCommand() {
        String output = isHost ? "You are the host." : "You are a peer.";

        println(output + " Your peer id: " + peerId);
    }

    private static void handleExitCommand() {
        if (currentWriter != null && currentWriter.equals(peerId)) {
            println("Releasing the lock before exiting...");
            send("LOCK_RELEASE " + peerId);
        }
        
        running = false;

        closeAll();
    }

    // -------------------- Log utilities --------------------
    
    private static void println(String message) {
        System.out.println(message);
    }
    
    private static void print(String message) {
        System.out.print(message);
    }
    
    private static void printError(String message) {
        System.err.println(message);
    }
}
