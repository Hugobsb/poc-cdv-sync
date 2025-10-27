# 🔒 P2P Lock — Transferable File Lock Over Peer-to-Peer Network

A lightweight **proof of concept** written in **Java (Maven)** that demonstrates how to form a small peer-to-peer "party" where **only one member at a time can hold a writable lock** over a shared file.

This example manages `./example.txt` and coordinates access between peers through simple socket communication — designed to test a use case for a project I want to start about **distributed save management**.

---

## ✨ Features

- 🧩 **Peer-to-peer connections** — no central server required.
- 🔁 **Transferable single-writer lock** — only one peer can write to the file at a time.
- 📂 **Cross-platform file handling** — works on Windows, Linux, and macOS.
- 💬 **Simple console interface** for testing and learning.
- 🪶 **Lightweight dependencies** — pure Java, no external frameworks.

---

## ⚙️ Requirements

- **Java 17+**
- **Maven 3.8+**
- Open network connectivity between peers (LAN or with proper port forwarding).

---

## 🚀 Getting Started

### 1. Clone the repository
```
git clone https://github.com/Hugobsb/poc-cdv-sync.git
cd poc-cdv-sync
```

### 2. Build the executable JAR
```
mvn clean package
```

This will create a bundled JAR at:
```
target/p2plock-1.0-SNAPSHOT-jar-with-dependencies.jar
```

### 3. Run the app
In one terminal, **start a host**:
```
java -jar target/p2plock-1.0-SNAPSHOT-jar-with-dependencies.jar
> host 5000
```

In another terminal or another computer, **join the host**:
```
java -jar target/p2plock-1.0-SNAPSHOT-jar-with-dependencies.jar
> join <host_ip> 5000
```

📝 *Note: On LAN, use your local IP (e.g., `192.168.x.x`). Over the Internet, you’ll need to port-forward and use your WAN IP.*

---

## 🧠 Usage Commands

Once connected to a party:

| Command            | Description                                |
|--------------------|--------------------------------------------|
| `help`             | Show all available commands                |
| `host <port>`      | Start hosting a party                      |
| `join <ip> <port>` | Join an existing host                      |
| `requestLock`      | Ask host for write permission              |
| `releaseLock`      | Release write permission                   |
| `write <text>`     | Write to `example.txt` (only if lock held) |
| `read`             | Read file contents                         |
| `whoami`           | Show your peer ID and current role         |
| `exit`             | Quit gracefully                            |

Example session:

```
> requestLock
> write Hello from Alice
> releaseLock
```

---

## 🧩 How It Works

Each peer runs the same Java process.  
- One peer starts as **host** — managing connection and the "writer lock" state.
- Others **join** the host over TCP sockets.
- Peers send text commands like `LOCK_REQUEST` or `LOCK_RELEASE`.
- Only one peer holds the "writer" token at any time, ensuring file integrity.

This pattern mimics **distributed file synchronization** while keeping the code minimal and educational.

---

## 🧰 Project Structure

```
p2plock/
 ├── pom.xml
 ├── src/
 │   └── main/java/com/poccdvsync/p2plock/
 │       ├── FileHandler.java   # Cross-platform file helper
 │       └── P2PLockApp.java    # Main peer-to-peer app logic
 ├── example.txt                # Git ignored auto-generated shared file
 └── target/                    # Maven build output
```

---

## ⚠️ Limitations

- Connections are simple TCP sockets (no encryption or discovery yet).
- Only one connection per peer (multi-peer synchronization is not yet implemented).
- Not intended for production — purely a **learning or prototype tool**.

---

## 💡 Future Ideas

- Use **libp2p** or **WebRTC** for robust peer networking;
- Implement **lock expiration** or **heartbeat** timeout handling;
- Add **synchronization of modified files** (pull/push diffs).

---

### 🌐 Author

**CDV Sync POC** — by Hugo B. S. Benedicto
Made with ☕ in Java for experimental P2P file synchronization.
