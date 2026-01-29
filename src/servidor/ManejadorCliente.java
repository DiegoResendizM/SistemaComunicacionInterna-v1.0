package comunicacion.servidor;

import java.io.*;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ManejadorCliente implements Runnable {

    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;
    private String nombreUsuario;
    private Servidor servidor;
    private boolean activo;

    public ManejadorCliente(Socket socket, Servidor servidor) {
        this.socket = socket;
        this.servidor = servidor;
        this.activo = true;
    }

    @Override
    public void run() {
        try {

            entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            salida = new PrintWriter(socket.getOutputStream(), true);

            String primeraLinea = entrada.readLine();

            if (primeraLinea != null) {
                if (primeraLinea.equals("LIST")) {

                    List<String> usuarios = servidor.getConnectedUsers();
                    for (String user : usuarios) {
                        salida.println(user);
                    }
                    salida.println("END_LIST");

                    cerrar();
                } else {

                    nombreUsuario = primeraLinea;

                    if (!nombreUsuario.trim().isEmpty()) {
                        servidor.clienteConectado(nombreUsuario);

                        servidor.broadcast("*** " + nombreUsuario + " se ha unido al chat ***", this);

                        String mensaje;
                        while (activo && (mensaje = entrada.readLine()) != null) {
                            String horaActual = obtenerHora();
                            String mensajeCompleto = "[" + horaActual + "] " + nombreUsuario + ": " + mensaje;

                            servidor.broadcast(mensajeCompleto, this);
                        }
                    }
                }
            }

        } catch (IOException e) {
            if (activo) {
                System.err.println("Error en comunicación con " + nombreUsuario + ": " + e.getMessage());
            }
        } finally {

            cerrar();
            if (nombreUsuario != null) {
                servidor.eliminarCliente(this);
                servidor.broadcast("*** " + nombreUsuario + " ha salido del chat ***", this);
            }
        }
    }

    public void enviarMensaje(String mensaje) {
        if (salida != null && activo) {
            try {
                salida.println(mensaje);
            } catch (Exception e) {
                System.err.println("Error al enviar mensaje a " + nombreUsuario);
            }
        }
    }

    public void cerrar() {
        try {
            activo = false;

            if (socket != null && !socket.isClosed()) {
                socket.shutdownInput();
                socket.close();
            }
            if (entrada != null) {
                entrada.close();
            }
            if (salida != null) {
                salida.close();
            }
        } catch (IOException e) {
            System.err.println("Error al cerrar conexión con " + nombreUsuario + ": " + e.getMessage());
        }
    }

    private String obtenerHora() {
        SimpleDateFormat formato = new SimpleDateFormat("HH:mm:ss");
        return formato.format(new Date());
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public boolean isActivo() {
        return activo;
    }
}
