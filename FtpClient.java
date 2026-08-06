import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class FtpClient {
    private boolean pasv = true;
    private boolean useIP6 = false;
    private boolean useExtended = true;
    private final int port;
    private int dataPort;
    private final String ip;
    private Socket serverSocket;
    private ServerSocket activeSocket;
    private PrintWriter out;
    private BufferedReader in;
    private Socket pasvSocket;
    private BufferedReader pasvIn;
    private Scanner scanner;

    public static final String[] COMMANDS = {
            "USER", "PASS", "QUIT", "LIST", "PORT", "PASV", "RETR", "PWD", "CWD", "CDUP",
            "EPRT", "EPSV", "TYPE", "MODE", "STRU", "MKD", "RMD","STOR","DELE"// Add MKD command
    };


    public static Map<String, String> commandMappings;

    static {
        commandMappings = new HashMap<String, String>();
        commandMappings.put("ls", "list");
        commandMappings.put("cd", "cwd");
        commandMappings.put("get", "retr");
    }

    public static final int USER = 0;
    public static final int PASS = 1;
    public static final int QUIT = 2;
    public static final int LIST = 3;
    public static final int PORT = 4;
    public static final int PASV = 5;
    public static final int RETR = 6;
    public static final int PWD = 7;
    public static final int CWD = 8;
    public static final int CDUP = 9;
    public static final int EPRT = 10;
    public static final int EPSV = 11;
    public static final int TYPE = 12;
    public static final int MODE = 13; // New constant for MODE command
    public static final int STRU = 14; // New constant for STRU command
    public static final int MKD = 15; // New constant for MKD command
    public static final int RMD = 16; // New constant for RMD command
    public static final int STOR = 17; // New constant for STOR command
    public static final int DELE = 18; // New constant for DELE command


    /**
     * Creates a new FtpClient, and opens the connection to the server.
     *
     * @param ip   IP address of the server.
     * @param port Server's port (usually 21).
     */
    public FtpClient(String ip, int port) {
        this.ip = ip;
        this.port = port;
        scanner = new Scanner(System.in);
        open();
    }

    private void open() {
        try {
            serverSocket = new Socket(ip, port);
            out = new PrintWriter(serverSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(serverSocket.getInputStream()));
            System.out.println(getLine());
        } catch (IOException e) {
            e.printStackTrace();
            System.out.println("Could not connect to " + ip + ":" + port);
        }
    }

    public void close() {
        try {
            out.println(COMMANDS[QUIT]);
            System.out.println(getLine());
            out.close();
            in.close();
            serverSocket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void login(String user, String pass) {
        out.println(COMMANDS[USER] + " " + user);
        System.out.println(getLine());
        out.println(COMMANDS[PASS] + " " + pass);
        System.out.println(getLine());
    }

    private String pasvIp;
    private int pasvPort;

    private void setPasv() {
        out.println(COMMANDS[PASV]);
        String response = getLine();

        if (!response.startsWith("227")) {
            abort("Error entering passive mode: " + response);
        }

        // Extract IP and port from the response (modify this part)
        String[] parts = response.split("[(),]");
        pasvIp = parts[1] + "." + parts[2] + "." + parts[3] + "." + parts[4];
        pasvPort = Integer.parseInt(parts[5]) * 256 + Integer.parseInt(parts[6]);

        try {
            pasvSocket = new Socket(pasvIp, pasvPort);
            pasvIn = new BufferedReader(new InputStreamReader(pasvSocket.getInputStream()));
        } catch (IOException e) {
            e.printStackTrace();
            abort("Error creating a data port: " + e.getMessage());
        }
        System.out.println("Passive mode set up on " + pasvIp + ":" + pasvPort);
    }

    public void pwd() {
        out.println(COMMANDS[PWD]);
        String response = getLine();

        if (!response.startsWith("257")) {
            System.out.println("Error getting current directory: " + response);
            return;
        }

        // Extract the directory path from the response
        String[] parts = response.split("\"");
        if (parts.length >= 2) {
            String directory = parts[1];
            System.out.println("Current directory: " + directory);
        } else {
            System.out.println("Error parsing directory path.");
        }
    }

    

    public void cdup() {
        out.println(COMMANDS[CDUP]);
        System.out.println(getLine());
    }
    public void list() {
        out.println(COMMANDS[LIST]);
        String response = getLine();
    
        if (!response.startsWith("150")) {
            System.out.println("Error listing directory: " + response);
            return;
        }
    
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equals("226 Directory listing complete.")) {
                    System.out.println(line);
                    break;
                }
                System.out.println(line);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    


    private String getLine() {
        try {
            String line = in.readLine();
            return line;
        } catch (IOException e) {
            System.out.println("Error reading response from server: " + e.getMessage());
        }
        return null;
    }

    private void abort(String msg) {
        System.out.println(msg);
        close();
        System.exit(1);
    }

    public void execute() {
        if (scanner == null) {
            System.out.println("Scanner not initialized.");
            return;
        }

        System.out.println("Below is a list of available commands. Note that all commands are case insensitive.");
        printCommands();
        System.out.println("Type 'quit' to exit the FTP client.");

        String command;
        while (true) {
            System.out.print("> ");
            command = scanner.nextLine().toLowerCase();
            if (command.equals("quit")) {
                break;
            } else if (command.equals("help")) {
                printCommands();
            } else {
                executeCmd(command);
            }
        }

        close();
    }

    private void executeCmd(String command) {
        String[] parts = command.split(" ", 2); // Use limit 2 to split into command and potential argument
        String cmd = parts[0];

        if (commandMappings.containsKey(cmd)) {
            cmd = commandMappings.get(cmd);
        }

        int index = -1;
        for (int i = 0; i < COMMANDS.length; i++) {
            if (COMMANDS[i].equalsIgnoreCase(cmd)) {
                index = i;
                break;
            }
        }

        switch (index) {
            case LIST:
                list();
                break;
            case USER:
                if (parts.length > 1) {
                    handleUserCommand(parts[1]); // Handle USER command with argument
                } else {
                    System.out.println("Missing username. Usage: user <username>");
                }
                break;
            case PASS:
                if (parts.length > 1) {
                    handlePassCommand(parts[1]); // Handle PASS command with argument
                } else {
                    System.out.println("Missing password. Usage: pass <password>");
                }
                break;
            case TYPE:
                if (parts.length > 1) {
                    handleTypeCommand(parts[1]); // Handle TYPE command with argument
                } else {
                    System.out.println("Missing argument. Usage: type <arg>");
                }
                break;
            case MODE:
                if (parts.length > 1) {
                    handleModeCommand(parts[1]); // Handle MODE command with argument
                } else {
                    System.out.println("Missing argument. Usage: mode <arg>");
                }
                break;
            case STRU:
                if (parts.length > 1) {
                    handleStruCommand(parts[1]); // Handle STRU command with argument
                } else {
                    System.out.println("Missing argument. Usage: stru <arg>");
                }
                break;
            case PASV:
                setPasv();
                break;
            case PWD:
                pwd();
                break;
            case CDUP:
                cdup();
                break;
            case CWD:
                if (parts.length > 1) {
                    handleCwdCommand(parts[1]); // Handle CWD command with argument
                } else {
                    System.out.println("Missing directory. Usage: cwd <directory>");
                }
                break;
            case RETR:
                if (parts.length > 1) {
                    retrieveFile(parts[1]); // Handle RETR command with filename argument
                } else {
                    System.out.println("Missing filename. Usage: retr <filename>");
                }
                break;
            case MKD: // Handle MKD command
                if (parts.length > 1) {
                    makeDirectory(parts[1]); // Handle MKD command with directory name argument
                } else {
                    System.out.println("Missing directory name. Usage: mkd <directory>");
                }
                break;
            case RMD:
                if (parts.length > 1) {
                    rmd(parts[1]); // Handle RMD command with directory name argument
                } else {
                    System.out.println("Missing directory name. Usage: rmd <directory>");
                }
                break;
            case STOR:
                if (parts.length > 1) {
                    storeFile(parts[1]); // Handle STOR command with filename argument
                } else {
                    System.out.println("Missing filename. Usage: stor <filename>");
                }
            case DELE:
                if (parts.length > 1) {
                    deleteFile(parts[1]); // Handle DELE command with filename argument
                } else {
                    System.out.println("Missing filename. Usage: dele <filename>");
                }
                break;
            default:
                System.out.println("Invalid command: " + cmd);
        }
    }

    private void makeDirectory(String directoryName) {
        out.println("MKD " + directoryName);
        String response = getLine();

        if (response.startsWith("257")) {
            System.out.println("Directory '" + directoryName + "' created successfully.");
        } else {
            System.out.println("Error creating directory: " + response);
        }
    }


    private void handleCwdCommand(String directory) {
        out.println(COMMANDS[CWD] + " " + directory);
        // Don't print the response here
    }

    private void handleUserCommand(String username) {
        out.println(COMMANDS[USER] + " " + username);
        System.out.println(getLine());
    }

    private void handlePassCommand(String password) {
        out.println(COMMANDS[PASS] + " " + password);
        String response = getLine();
        System.out.println(response); // Print the authentication response
    
        if (response.startsWith("230")) { // Check if authentication is successful
            // Send additional commands in the background
            sendCommandsInBackground("TYPE I", "MODE S", "STRU F");
        }
    }
    
    public void deleteFile(String fileName) {
        out.println("DELE " + fileName);
        String response = getLine();

        if (response.startsWith("250")) {
            System.out.println("File " + fileName + " deleted successfully.");
        } else {
            System.out.println("Error deleting file: " + response);
        }
    }

    public void retrieveFile(String fileName) {
        out.println("RETR " + fileName);
        String response = getLine();
    
        if (response.startsWith("150")) {
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(fileName);
                BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(fileOutputStream);
    
                Socket dataSocket;
                if (pasv) {
                    dataSocket = pasvSocket;
                } else {
                    dataSocket = activeSocket.accept();
                }
    
                InputStream inputStream = dataSocket.getInputStream();
                byte[] buffer = new byte[1024];
                int bytesRead;
                boolean fileContentStarted = false;
    
                // Read data from the input stream and write it to the file output stream
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    if (!fileContentStarted) {
                        // Search for the start of file content (after PNG header)
                        String data = new String(buffer, 0, bytesRead, "UTF-8");
                        int startIndex = data.indexOf("PNG");
                        if (startIndex >= 0) {
                            fileContentStarted = true;
                            bufferedOutputStream.write(buffer, startIndex, bytesRead - startIndex);
                        }
                    } else {
                        bufferedOutputStream.write(buffer, 0, bytesRead);
                    }
                }
    
                bufferedOutputStream.close();
                inputStream.close();
    
                if (!pasv) {
                    dataSocket.close();
                }
    
                System.out.println("File " + fileName + " retrieved successfully.");
            } catch (IOException e) {
                System.out.println("Error retrieving file: " + e.getMessage());
            }
        } else {
            System.out.println("Error retrieving file: " + response);
        }
    }
    
    

    

    private void handleTypeCommand(String typeArg) {
        // Send the TYPE command to the server
        out.println(COMMANDS[TYPE] + " " + typeArg);
        System.out.println(getLine()); // Print the response from the server
    }

    private void handleModeCommand(String modeArg) {
        // Send the MODE command to the server
        out.println(COMMANDS[MODE] + " " + modeArg);
        System.out.println(getLine()); // Print the response from the server
    }

    private void handleStruCommand(String struArg) {
        // Send the STRU command to the server
        out.println(COMMANDS[STRU] + " " + struArg);
        System.out.println(getLine()); // Print the response from the server
    }

    public void rmd(String directoryName) {
        out.println(COMMANDS[RMD] + " " + directoryName);
        System.out.println(getLine());
    }

    public void storeFile(String fileName) {
        out.println("STOR " + fileName);
        String response = getLine();
    
        if (response.startsWith("150")) {
            try {
                File file = new File(fileName);
                FileInputStream fileInputStream = new FileInputStream(file);
                BufferedInputStream bufferedInputStream = new BufferedInputStream(fileInputStream);
    
                Socket dataSocket;
                if (pasv) {
                    dataSocket = pasvSocket;
                } else {
                    dataSocket = activeSocket.accept();
                }
    
                OutputStream outputStream = dataSocket.getOutputStream();
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = bufferedInputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
    
                outputStream.close();
                bufferedInputStream.close();
    
                if (!pasv) {
                    dataSocket.close();
                }
    
                // Wait for server response
                response = getLine();
                System.out.println(response); // Print the response from the server
                if (response.startsWith("226")) {
                    System.out.println("File " + fileName + " stored successfully.");
                } else {
                    System.out.println("Error storing file: " + response);
                }
            } catch (IOException e) {
                System.out.println("Error storing file: " + e.getMessage());
            }
        } else {
            System.out.println("Error storing file: " + response);
        }
    }
    
    

    private void printCommands() {
        System.out.println("retr [file] -> Retrieves [file] from the server and stores it in the client's working directory.");
        System.out.println("list         -> Lists the files and directories in the server's working directory.");
        System.out.println("cwd [dir]    -> Changes the server's working directory to [dir].");
        System.out.println("cdup            -> Goes up one directory. 'cd ..' also works.");
        System.out.println("pwd             -> Prints out the server's current working directory.");
        System.out.println("pasv            -> Changes to passive mode.");
        System.out.println("help            -> Prints this message.");
        System.out.println("quit            -> Closes the connection to FTP server.");
    }

    private void sendCommandsInBackground(String... commands) {
        new Thread(() -> {
            for (String cmd : commands) {
                out.println(cmd);
                System.out.println(getLine());
            }
        }).start();
    }

    public static void main(String[] args) {
        // Check if there are enough arguments
        if (args.length < 2) {
            System.out.println("Usage: java FtpClient <server_address> <server_port>");
            return;
        }

        // Extract server address and port from command line arguments
        String serverAddress = args[0];
        int serverPort;
        try {
            serverPort = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            System.out.println("Invalid port number. Please enter a valid integer.");
            return;
        }

        // Create and execute the FTP client
        FtpClient ftpClient = new FtpClient(serverAddress, serverPort);
        ftpClient.execute();
    }
}
