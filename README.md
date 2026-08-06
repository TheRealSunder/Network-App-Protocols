# Network Application Protocols

A set of small Java programs implementing application-layer network protocols over TCP and UDP: a custom FTP client/server pair and a UDP sender/receiver pair.

## FTP client and server

`FtpClient.java` and `FTPServer.java` implement a subset of the FTP protocol from scratch over raw sockets, without any FTP library.

The server listens on port 21, handles one client per thread and supports:

- Authentication via `USER` and `PASS` against an in-memory user list.
- Directory browsing: `PWD`, `CWD`, `CDUP`, `LIST`, `MKD`, `RMD`.
- File transfer: `RETR`, `STOR`, `DELE`.
- Transfer configuration: `TYPE`, `MODE`, `STRU`, `PASV`.

The client is an interactive console tool: it connects to a server, prints the available commands and lets you type FTP commands directly (`ls`, `cd` and `get` are mapped to their FTP equivalents for convenience).

Run the server first, then the client, pointing it at the server's address and port:

```
java FTPServer
java FtpClient <server_address> <server_port>
```

Note: the server's source and destination directories are hardcoded local paths; update `DIR_ROOT` and `DEST_ROOT` in `FTPServer.java` before running it on your machine.

## UDP sender and receiver

`SenderTest.java` and `ReceiverTest.java` are a minimal request-free UDP messaging pair, used to demonstrate connectionless datagram communication.

The receiver binds to a port you supply and prints every message it gets, until it receives the literal message `exit`. The sender asks for its own binding port, the receiver's port and then sends whatever you type, line by line, to a hardcoded receiver address.

Run the receiver first, then the sender:

```
java ReceiverTest
java SenderTest
```

Note: the sender targets a hardcoded IP address (`192.168.1.9`); update `receiverAddress` in `SenderTest.java` to match the receiver's actual machine.

## Files

```
FtpClient.java     interactive FTP client
FTPServer.java      multi-threaded FTP server
SenderTest.java     UDP message sender
ReceiverTest.java   UDP message receiver
```

`FtpClient-1.java`, `FTPServer-1.java` and `ReceiverTest-1.java` are earlier drafts of the files above, kept alongside them in this folder; only the non-suffixed versions are referenced here.

## Background

Built as coursework on socket programming and application-layer protocol design: the FTP pair covers a stateful, command/response protocol over TCP, while the UDP pair covers connectionless datagram messaging.
