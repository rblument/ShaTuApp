package edu.regis.shatu.svc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;

import com.google.gson.Gson;

import org.junit.jupiter.api.Test;

/**
 * Checks that the code that starts the server finds out when the port is taken.
 * Every test uses a port it finds free, never the real ShaTu port.
 */
class ShaTuServerBindTest {

    private final Gson gson = new Gson();

    @Test
    void bindFailsWhenThePortIsInUse() throws Exception {
        try (ServerSocket holder = new ServerSocket(0)) {
            ShaTuServer server = new ShaTuServer(holder.getLocalPort(), () -> request -> new TutorReply("OK"));

            assertThrows(BindException.class, server::bind);

            // Nothing was opened, so closing is still safe.
            server.close();
        }
    }

    @Test
    void serverAnswersAConnectionOnAFreePort() throws Exception {
        int port = freePort();
        ShaTuServer server = new ShaTuServer(port, () -> request -> new TutorReply("OK"));
        server.bind();
        Thread thread = startThread(server);

        try {
            assertEquals("OK", askForStatus(port));
        } finally {
            server.close();
            thread.join(5000);
        }
        assertFalse(thread.isAlive());
    }

    @Test
    void serverStartsAfterTheHolderReleasesThePort() throws Exception {
        ServerSocket holder = new ServerSocket(0);
        int port = holder.getLocalPort();
        ShaTuServer server = new ShaTuServer(port, () -> request -> new TutorReply("OK"));

        try {
            assertThrows(BindException.class, server::bind);
        } finally {
            holder.close();
        }

        server.bind();
        Thread thread = startThread(server);

        try {
            assertEquals("OK", askForStatus(port));
        } finally {
            server.close();
            thread.join(5000);
        }
        assertFalse(thread.isAlive());
    }

    private static int freePort() throws IOException {
        try (ServerSocket probe = new ServerSocket(0)) {
            return probe.getLocalPort();
        }
    }

    private static Thread startThread(ShaTuServer server) {
        Thread thread = new Thread(server, "ShaTuServerBindTest");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    /**
     * Sends one request to the server on the given port and returns the status
     * of the reply.
     */
    private String askForStatus(int port) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(5000);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out.println(gson.toJson(new ClientRequest(ServerRequestType.NEW_EXAMPLE)));
            return gson.fromJson(in.readLine(), TutorReply.class).getStatus();
        }
    }
}
