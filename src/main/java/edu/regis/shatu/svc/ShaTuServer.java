/*
 * SHATU: SHA-256 Tutor
 * 
 *  (C) Johanna & Richard Blumenthal, All rights reserved
 * 
 *  Unauthorized use, duplication or distribution without the authors'
 *  permission is strictly prohibited.
 * 
 *  Unless required by applicable law or agreed to in writing, this
 *  software is distributed on an "AS IS" basis without warranties
 *  or conditions of any kind, either expressed or implied.
 */
package edu.regis.shatu.svc;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.Gson;

/**
 * A socket-based server providing client access to the ShaTu tutor.
 *
 * Protocol msg ::= &lt;cmd> &lt;argData> <br>
 * &lt;cmd> ::= :CreateStudentAccount | :LaunchSession | :SignIn | <br>
 * :RequestHint | :RequestCorrectAnswer | :CompletedStep | :CompletedTask <br>
 * The &lt;argData> for each command is documented in the TutorSvc interface.
 *
 * @author Rickb
 */
public class ShaTuServer implements Runnable {

    /**
     * Port on which this server (ShaTu tutor) is listening for client connections.
     */
    public static final int PORT = 53636;

    /**
     * Handler for logging messages.
     */
    private static final Logger LOGGER
            = Logger.getLogger(ShaTuServer.class.getName());

    /**
     * Hard cap on request size to guard against malformed/oversized payloads.
     */
    private static final int MAX_REQUEST_LENGTH = 8192;

    /**
     * Sent back when the tutor throws while handling a request, so the client
     * gets an error reply instead of no reply.
     */
    static final String REQUEST_FAILED_MESSAGE =
            "The tutor couldn't handle that request. Please try again.";

    /**
     * The socket listening for connections from the client
     */
    private ServerSocket server;

    /**
     * The port this server listens on.
     */
    private final int port;

    /**
     * Makes the tutor for each new connection.
     */
    private final Supplier<TutorSvc> tutorFactory;

    /**
     * A server on PORT that uses a new ShaTuTutor for each connection.
     */
    public ShaTuServer() {
        this(PORT, ShaTuTutor::new);
    }

    /**
     * A server on the given port that uses the given tutors. Used by tests.
     *
     * @param port the port to listen on
     * @param tutorFactory makes the tutor for each connection
     */
    ShaTuServer(int port, Supplier<TutorSvc> tutorFactory) {
        this.port = port;
        this.tutorFactory = tutorFactory;
    }

    /**
     * Opens the server socket on this server's port. Call it before starting
     * the thread that runs this server, so the code that starts the server finds
     * out when the port is already in use. Does nothing if the socket is already
     * open, and run() calls it too, so a server that is only run still works.
     *
     * @throws IOException if the socket cannot be opened, for example when
     * another program or another copy of ShaTu is using the port
     */
    public void bind() throws IOException {
        if (server == null) {
            server = new ServerSocket(port);
        }
    }

    /**
     * Closes the server socket, which ends run(). Does nothing if the socket
     * was never opened.
     *
     * @throws IOException if the socket cannot be closed
     */
    public void close() throws IOException {
        if (server != null) {
            server.close();
        }
    }

    /**
     * Create a server socket that waits for connection requests from a client,
     * which are handled by spawning a new ShaTuConnection, with an associated
     * new ShaTu tutor, that handles all subsequent communication between the 
     * client and sever.
     */
    @Override
    public void run() {
        try {
            bind();

            while (true) {
                new ShaTuConnection(server.accept()).run();
            }

        } catch (IOException e) {
            if (server != null && server.isClosed()) {
                LOGGER.info("ShaTu server closed.");
            } else {
                LOGGER.log(Level.SEVERE, "EncryptionServer.run()", e);
            }
        }
    }

    /**
     * A connection to a client which handles ShaTu tutoring requests to the
     * server (tutor).
     */
    private class ShaTuConnection implements Runnable {

        /**
         * The socket connection with the client
         */
        private final Socket client;

        /**
         * Stream from which messages from the client socket can be read
         */
        private BufferedReader in;

        /**
         * Stream from which messages to the client socket can be written
         */
        private PrintWriter out;

        /**
         * The ShaTu tutor associated with this connection.
         */
        private final TutorSvc tutor;

        /**
         * Initialize this connection by creating a new ShaTu tutor that is
         * communicating with the client associated with the given socket.
         *
         * @param client an established socket connection to a client
         */
        public ShaTuConnection(Socket client) {
            this.client = client;

            tutor = tutorFactory.get();
        }


        /**
         * Read a JSon encoded request from the client to the ShaTu tutor.
         */
        @Override
        public void run() {
            Gson gson = new Gson();
            try {
                in = new BufferedReader(
                        new InputStreamReader(client.getInputStream()));
                out = new PrintWriter(client.getOutputStream(), true);

                String msg = in.readLine();
                if (msg == null || msg.isEmpty()) {
                    LOGGER.warning("Received empty request");
                    return;
                }
                if (msg.length() > MAX_REQUEST_LENGTH) {
                    LOGGER.warning("Request exceeded max length and was rejected");
                    return;
                }
                
                String reply;
                try {
                    ClientRequest request = gson.fromJson(msg, ClientRequest.class);

                    reply = gson.toJson(tutor.request(request));
                } catch (RuntimeException e) {
                    // Connections are handled on the thread that accepts them,
                    // so an exception here would stop the server for good.
                    LOGGER.log(Level.SEVERE, "Tutor failed to handle a request", e);
                    reply = gson.toJson(new TutorReply(":ERR", REQUEST_FAILED_MESSAGE));
                }

                out.println(reply);

                out.flush();

            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "EncryptionConnection.run()", e);
            } finally {
                // About as ugly as it gets, but the following code ensures that
                // we've at least tried to close an open socket and its associated
                // input and output streams in every possible error scenario
                // If we didn't, it's possible that we're leaking memory.
                try {
                    if (out != null) {
                        out.close();
                    }
                } finally {
                    try {
                        if (in != null) {
                            in.close();
                        }
                    } catch (IOException e) {
                        LOGGER.log(Level.SEVERE, "Unable to close client socket in", e);
                    } finally {
                        try {
                            if (client != null) {
                                client.close();
                            }
                        } catch (IOException e) {
                            LOGGER.log(Level.SEVERE, "Unable to close client socket in", e);
                        }
                    }
                }
            }
        }
    }
}
