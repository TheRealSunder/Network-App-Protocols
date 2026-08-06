import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class FTPServer {

    private static final int PORT = 21;
    private static final String DIR_ROOT = "C:\\Users\\Dakuy\\Desktop\\NSCOM01\\please\\folder1";
    private static final String DEST_ROOT = "C:\\Users\\Dakuy\\Desktop\\NSCOM01\\please\\folder2";

    private static final List<String[]> users = new ArrayList<>();

    // Initialize the list of users with their usernames and passwords
    static {
        users.add(new String[]{"john", "1234"});
        users.add(new String[]{"jane", "5678"});
        users.add(new String[]{"joe", "qwerty"});
    }

    public static void main(String[] args) {
        try {
            // Create a server socket to listen for incoming connections on the specified port
            ServerSocket serverSocket = new ServerSocket(PORT);
            System.out.println("FTP Server started on port " + PORT + " at IP address " + InetAddress.getLocalHost().getHostAddress());

            while (true) {
                // Accept a new client connection
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());
                // Create a new thread to handle the client connection
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                Thread clientThread = new Thread(clientHandler);
                clientThread.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Inner class to handle client connections
    static class ClientHandler implements Runnable {

        private final Socket clientSocket;
        private File directory;
        private File destRoot;
        private String currentUser;
        private boolean loggedIn = false;
        private DataTransferMode transferMode;
        private int pasvPort;

        ClientHandler(Socket clientSocket) {
            this.clientSocket = clientSocket;
            this.directory = new File(System.getProperty("user.dir"));
            this.destRoot = this.directory;
            this.transferMode = DataTransferMode.BINARY;
        }

        @Override
        public void run() {
            try {
                PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

                out.println("220 Welcome to the FTP server");

                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println("Client: " + line);
                    if (line.equalsIgnoreCase("quit")) {
                        out.println("221 Goodbye.");
                        break;
                    } else if (!loggedIn) {
                        if (line.startsWith("USER")) {
                            handleUserCommand(line, out, in);
                        } else if (line.startsWith("PASS")) {
                            handlePassCommand(line, out);
                        } else {
                            out.println("530 Not logged in. Please authenticate with USER and PASS commands.");
                        }
                    } else {
                        if (line.startsWith("TYPE")) {
                            handleTypeCommand(line, out);
                        } else if (line.startsWith("MODE")) {
                            handleModeCommand(line, out);
                        } else if (line.startsWith("STRU")) {
                            handleStruCommand(line, out);
                        } else if (line.equalsIgnoreCase("PWD")) {
                            printWorkingDirectory(out);
                        } else if (line.equalsIgnoreCase("PASV")) {
                            out.println(getPasvResponse());
                        } else if (line.equalsIgnoreCase("LIST")) {
                            PrintWriter dataOut = new PrintWriter(clientSocket.getOutputStream(), true);
                            listFiles(out);
                        } else if (line.toLowerCase().startsWith("retr")) {
                            retrieveFile(line, out);
                        } else if (line.equalsIgnoreCase("CDUP")) {
                            changeToParentDirectory(out);
                        } else if (line.startsWith("MKD")) {
                            handleCwdCommand(line, out);
                        } else if (line.toLowerCase().startsWith("rmd")) {
                            removeDirectory(line.substring(4).trim(), out);
                        } else if (line.startsWith("CWD")) {
                            CwdCommand(line, out);
                        } else if (line.toLowerCase().startsWith("stor")) {
                            handleStorCommand(line, in, out);
                        } else if (line.startsWith("dele")) {
                            deleteFile(line.substring(4).trim(), out);
                        } else {
                            out.println("500 Syntax error, command unrecognized.");
                        }
                    }
                    if (line.equalsIgnoreCase("quit")) {
                        loggedIn = false;
                    }
                }

                in.close();
                out.close();
                clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // Create a directory with the given folder name
        private void createDirectory(String folderName) {
            try {
                Path directory = Paths.get(folderName);
                Files.createDirectories(directory);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // Handle the USER command to authenticate the user
        private void handleUserCommand(String command, PrintWriter out, BufferedReader in) {
            String[] parts = command.split(" ", 2);
            if (parts.length < 2) {
                out.println("501 Syntax error in parameters or arguments.");
            } else {
                String username = parts[1];
                boolean userExists = false;
                for (String[] user : users) {
                    if (user[0].equalsIgnoreCase(username)) {
                        userExists = true;
                        break;
                    }
                }
                if (userExists) {
                    currentUser = username;
                    out.println("331 User " + username + " OK. Please enter your password.");
                } else {
                    out.println("430 Invalid username.");
                }
            }
        }

        // Handle the STOR command to store a file on the server
        private void handleStorCommand(String command, BufferedReader in, PrintWriter out) {
            String[] parts = command.split("\\s+");
            if (parts.length < 2) {
                out.println("501 Syntax error in parameters or arguments.");
            } else {
                String filename = parts[1];
                storeFile(filename, in, out);
            }
        }

        // Handle the PASS command to authenticate the user's password
        private void handlePassCommand(String command, PrintWriter out) {
            if (currentUser == null) {
                out.println("503 Bad sequence of commands. Send USER command first.");
                return;
            }
            String[] parts = command.split(" ", 2);
            if (parts.length < 2) {
                out.println("501 Syntax error in parameters or arguments.");
            } else {
                String password = parts[1];
                if (isValidPassword(currentUser, password)) {
                    out.println("230 User logged in. Setting up additional commands in the background.");
                    loggedIn = true;
                    this.transferMode = DataTransferMode.IMAGE;
                } else {
                    out.println("530 Password incorrect.");
                }
                currentUser = null;
            }
        }

        // Check if the given password is valid for the given username
        private boolean isValidPassword(String username, String password) {
            for (String[] user : users) {
                if (user[0].equalsIgnoreCase(username) && user[1].equals(password)) {
                    return true;
                }
            }
            return false;
        }

        // Handle the TYPE command to set the data transfer mode
        private void handleTypeCommand(String command, PrintWriter out) {
            String[] parts = command.split("\\s+");
            if (parts.length >= 2) {
                String transferModeArg = parts[1].toUpperCase();
                switch (transferModeArg) {
                    case "A":
                        this.transferMode = DataTransferMode.ASCII;
                        out.println("200 Command okay: " + command);
                        break;
                    case "I":
                        this.transferMode = DataTransferMode.BINARY;
                        out.println("200 Command okay: " + command);
                        break;
                    default:
                        out.println("504 Command not implemented for that parameter.");
                }
            } else {
                out.println("501 Syntax error in parameters or arguments.");
            }
        }

        // Handle the MODE command to set the data transfer mode
        private void handleModeCommand(String command, PrintWriter out) {
            String[] parts = command.split("\\s+");
            if (parts.length >= 2) {
                String transferModeArg = parts[1].toUpperCase();
                switch (transferModeArg) {
                    case "S":
                        this.transferMode = DataTransferMode.STREAM;
                        out.println("200 Transfer mode set to Stream.");
                        break;
                    default:
                        out.println("504 Command not implemented for that parameter.");
                }
            } else {
                out.println("501 Syntax error in parameters or arguments.");
            }
        }

        // Handle the STRU command to set the file structure
        private void handleStruCommand(String command, PrintWriter out) {
            String[] parts = command.split("\\s+");
            if (parts.length >= 2) {
                String structureArg = parts[1].toUpperCase();
                switch (structureArg) {
                    case "F":
                        out.println("200 Structure set to File: " + command);
                        break;
                    default:
                        out.println("504 Command not implemented for that parameter.");
                }
            } else {
                out.println("501 Syntax error in parameters or arguments.");
            }
        }

        // Get the response for the PASV command to enter passive mode
        private String getPasvResponse() {
            try {
                ServerSocket pasvSocket = new ServerSocket(0);
                pasvPort = pasvSocket.getLocalPort();
                String ip = clientSocket.getInetAddress().getHostAddress();
                return "227 Entering Passive Mode (" + ip.replace(".", ",") + "," + (pasvPort / 256) + "," + (pasvPort % 256) + ")";
            } catch (Exception e) {
                e.printStackTrace();
                return "500 Error in setting up passive mode.";
            }
        }

        // List the files in the current directory
        private void listFiles(PrintWriter commandOut) {
            if (!loggedIn) {
                commandOut.println("530 Please login with USER and PASS.");
                return;
            }

            File[] files = directory.listFiles();
            if (files == null) {
                commandOut.println("550 Unable to list directory contents.");
                return;
            }

            commandOut.println("150 Here comes the directory listing.");

            for (File file : files) {
                commandOut.println((file.isDirectory() ? "d" : "-") + "\t" + file.getName());
            }

            commandOut.println("226 Directory listing complete.");
        }

        // Retrieve a file from the server
        private void retrieveFile(String command, PrintWriter out) {
            String filename = command.substring(5).trim();
            File sourceFile = new File(DIR_ROOT, filename);
            File destinationFile = new File(DEST_ROOT, filename);

            if (!sourceFile.exists() || !sourceFile.isFile()) {
                out.println("550 File not found.");
                return;
            }

            try (FileInputStream fis = new FileInputStream(sourceFile);
                 BufferedOutputStream dataOut = new BufferedOutputStream(new FileOutputStream(destinationFile))) {

                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    dataOut.write(buffer, 0, bytesRead);
                }

                out.println("226 Transfer complete.");
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                out.println("550 File not found.");
            } catch (IOException e) {
                e.printStackTrace();
                out.println("550 Error during file transfer.");
            }
        }

        // Print the current working directory
        private void printWorkingDirectory(PrintWriter out) {
            try {
                String currentDirectory = directory.getCanonicalPath().replace("\\", "/");
                out.println("257 \"" + currentDirectory + "\" is the current directory");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // Change to the parent directory
        private void changeToParentDirectory(PrintWriter out) {
            cwd("../");
            out.println("250 Directory changed successfully.");
        }

        // Change the current working directory
        private void cwd(String path) {
            File tempDirectory = new File(path);
            if (tempDirectory.isAbsolute()) {
                if (tempDirectory.isDirectory() && tempDirectory.exists()) {
                    directory = tempDirectory;
                    System.out.println("250 Directory successfully changed.");
                } else {
                    System.out.println("550 Failed to change directory.");
                }
            } else {
                tempDirectory = new File(directory, path);
                if (tempDirectory.exists() && tempDirectory.isDirectory()) {
                    directory = tempDirectory;
                    try {
                        directory = directory.getCanonicalFile();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    System.out.println("250 Directory successfully changed.");
                } else {
                    System.out.println("550 Failed to change directory.");
                }
            }
        }

        // Delete a file from the server
        private void deleteFile(String filename, PrintWriter out) {
            File fileToDelete = new File(directory, filename);

            if (fileToDelete.exists() && fileToDelete.isFile()) {
                if (fileToDelete.delete()) {
                    out.println("250 File successfully deleted.");
                } else {
                    out.println("550 Failed to delete file.");
                }
            } else {
                out.println("550 File not found.");
            }
        }

        // Store a file on the server
        private void storeFile(String filename, BufferedReader in, PrintWriter out) {
            try {
                File destinationFile = new File(DEST_ROOT, filename);
        
                if (destinationFile.exists()) {
                    out.println("550 File already exists in the destination directory.");
                    return;
                }
        
                out.println("150 Ok to send data.");
        
                FileOutputStream fileOutputStream = new FileOutputStream(destinationFile);
        
                byte[] buffer = new byte[4096];
                int bytesRead;
                InputStream inputStream = clientSocket.getInputStream();
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    fileOutputStream.write(buffer, 0, bytesRead);
                }
        
                fileOutputStream.close();
                inputStream.close();
        
                out.println("226 File stored successfully.");
            } catch (IOException e) {
                e.printStackTrace();
                out.println("550 Error storing file.");
            }
        }

        // Handle the MKD command to create a directory
        private void handleCwdCommand(String command, PrintWriter out) {
            String[] parts = command.split("\\s+");
            if (parts.length < 2) {
                out.println("501 Syntax error in parameters or arguments.");
            } else {
                String folderName = parts[1];
                createDirectory(folderName);
                out.println("257 Directory created: " + folderName);
            }
        }

        // Handle the CWD command to change the current working directory
        private void CwdCommand(String command, PrintWriter out) {
            String[] parts = command.split(" ");
            if (parts.length < 2) {
                System.out.println("Missing directory. Usage: cwd <directory>");
            } else {
                String directory = parts[1];
                cwd(directory);
            }
        }

        // Remove a directory from the server
        private void removeDirectory(String directoryName, PrintWriter out) {
            File dirToRemove = new File(DIR_ROOT, directoryName);

            if (dirToRemove.exists() && dirToRemove.isDirectory()) {
                if (dirToRemove.delete()) {
                    out.println("250 Directory successfully removed.");
                } else {
                    out.println("550 Failed to remove directory.");
                }
            } else {
                out.println("550 Directory not found.");
            }
        }
    }

    private enum DataTransferMode {
        ASCII,
        BINARY,
        EBCDIC,
        IMAGE,
        STREAM
    }
}
