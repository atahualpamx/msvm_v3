package com.misistemavendemas.socket;

/**
 *
 * @author fgarcia
 */
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SocketCliente{
    final int PUERTO = 5000;
    byte[] buffer = new byte[1024];
    
    
    public SocketCliente(){} //Se usa el constructor para cliente de Conexion

    public void startClient() //Método para iniciar el cliente
    {
        try
        {
            InetAddress direccion = InetAddress.getByName("localhost");
            DatagramSocket socketUDP = new DatagramSocket();
            String mensaje = "Impresoras";
            buffer = mensaje.getBytes();
            DatagramPacket pregunta = new DatagramPacket(buffer, buffer.length, direccion, PUERTO);
            socketUDP.send(pregunta);
            
            DatagramPacket peticion = new DatagramPacket(buffer, buffer.length);
            socketUDP.receive(peticion);
            mensaje = new String(peticion.getData());
            Logger.getLogger(SocketCliente.class.getCanonicalName()).log(Level.INFO, null, mensaje);
            socketUDP.close();
        }
        catch (Exception e)
        {
            System.out.println(e.getMessage());
        }
    }
}
