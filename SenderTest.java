import java.net.*;
import java.util.Scanner;

public class SenderTest {

    public static void main(String[] args) {
        System.out.println("Starting Sender program");
        Scanner scanner = new Scanner(System.in);

        try (DatagramSocket UDPSock = new DatagramSocket()) {
            System.out.print("Enter sender's binding port: ");
            int senderPort = scanner.nextInt();
            scanner.nextLine();  

            System.out.print("Enter receiver's port: ");
            int receiverPort = scanner.nextInt();
            scanner.nextLine(); 

            InetAddress receiverAddress = InetAddress.getByName("192.168.1.9");

            while (true) {
                System.out.print("Enter message (type 'exit' to quit): ");
                String mesg = scanner.nextLine();

                DatagramPacket datagram = new DatagramPacket(mesg.getBytes(), mesg.length(), receiverAddress, receiverPort);
                UDPSock.send(datagram);

                if (mesg.equalsIgnoreCase("exit")) {
                    System.out.println("Exiting Sender program");
                    break;
                } else {
                    System.out.println("Message sent successfully");
                }
            }

        } catch (Exception e) {
            System.out.println("Error: " + e.toString());
        }
    }
}
