import java.net.*;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReceiverTest {

    public static void main(String[] args) {
        System.out.println("Starting Receiver program");
        DatagramSocket UDPSock;
        int portnum = 0;

        try {
            UDPSock = new DatagramSocket(null);
            System.out.print("Socket created. Enter port for binding: ");
            portnum = Integer.parseInt(new Scanner(System.in).next());
            UDPSock.bind(new InetSocketAddress(portnum));
        } catch (Exception e) {
            System.out.println("Error creating socket" + e.toString());
            return;
        }

        System.out.println("Socket bound to port " + portnum);
        byte[] packetbuffer = new byte[1024];
        DatagramPacket datagram = new DatagramPacket(packetbuffer, packetbuffer.length);

        do {
            try {
                UDPSock.receive(datagram);
                String mesg = new String(datagram.getData(), 0, datagram.getLength());
                System.out.println("Received message: " + mesg);

                if (mesg.equalsIgnoreCase("exit")) {
                    System.out.println("Exiting Receiver program");
                    break;
                }
            } catch (Exception e) {
                System.out.println(e.toString());
            }
        } while (true);

        // Close the socket
        UDPSock.close();
    }
}
