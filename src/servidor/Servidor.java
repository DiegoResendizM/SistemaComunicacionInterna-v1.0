package comunicacion.servidor;

import gui.ServidorGUI;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class Servidor {
    
    private static final int PUERTO = 5000;
    private ServerSocket serverSocket;
    private List<ManejadorCliente> clientes;
    private ServidorGUI gui;
    private boolean ejecutando;

    public Servidor(ServidorGUI gui) {
        this.gui = gui;
        this.clientes = new ArrayList<>();
        this.ejecutando = false;
    }

    public void iniciar() {
        try {
            serverSocket = new ServerSocket(PUERTO);
            ejecutando = true;
            gui.agregarLog("Servidor iniciado en puerto " + PUERTO);

            while (ejecutando) {
                try {
                    Socket clienteSocket = serverSocket.accept();

                    ManejadorCliente manejador = new ManejadorCliente(clienteSocket, this);
                    clientes.add(manejador);

                    Thread hiloCliente = new Thread(manejador);
                    hiloCliente.setDaemon(true); 
                    hiloCliente.start();
                    
                } catch (IOException e) {
                    if (ejecutando) {
                        gui.agregarLog("Error al aceptar cliente: " + e.getMessage());
                    }
                }
            }
            
        } catch (IOException e) {
            gui.agregarLog("Error al iniciar servidor: " + e.getMessage());
        }
    }

    public void detener() {
        try {
            ejecutando = false;

            for (ManejadorCliente cliente : clientes) {
                cliente.cerrar();
            }
            clientes.clear();

            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            
            gui.agregarLog("Servidor detenido");
            
        } catch (IOException e) {
            gui.agregarLog("Error al detener servidor: " + e.getMessage());
        }
    }

    public synchronized void broadcast(String mensaje, ManejadorCliente remitente) {
        gui.agregarLog("Broadcast: " + mensaje);
        
        for (ManejadorCliente cliente : clientes) {
            if (cliente != remitente) {
                cliente.enviarMensaje(mensaje);
            }
        }
    }

    public synchronized void eliminarCliente(ManejadorCliente cliente) {
        clientes.remove(cliente);
        gui.eliminarUsuario(cliente.getNombreUsuario());
        gui.agregarLog(cliente.getNombreUsuario() + " se ha desconectado");
    }

    public void clienteConectado(String nombreUsuario) {
        gui.agregarUsuario(nombreUsuario);
        gui.agregarLog(nombreUsuario + " se ha conectado");
    }

    public synchronized List<String> getConnectedUsers() {
        List<String> users = new ArrayList<>();
        for (ManejadorCliente cliente : clientes) {
            if (cliente.getNombreUsuario() != null) {
                users.add(cliente.getNombreUsuario());
            }
        }
        return users;
    }
}