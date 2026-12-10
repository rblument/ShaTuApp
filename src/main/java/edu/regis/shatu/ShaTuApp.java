/*
 * SHATU: SHA-256 Tutor
 * 
 *  (C) Johanna & Richard Blumenthal, All rights reserved
 * 
 *  Unauthorized use, duplication or distribution without the authors'
 *  permission is strictly prohibted.
 * 
 *  Unless required by applicable law or agreed to in writing, this
 *  software is distributed on an "AS IS" basis without warranties
 *  or conditions of any kind, either expressed or implied.
 *
 * Excited to get started! - Peter Kay
 */

package edu.regis.shatu;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;

import javax.swing.JOptionPane;

import edu.regis.shatu.svc.ShaTuServer;
import edu.regis.shatu.util.ErrorLogFile;
import edu.regis.shatu.util.ResourceMgr;
import edu.regis.shatu.view.MainFrame;

/**
 * A standalone implementation of the SHA-256 intelligent tutoring application.
 * @author rickb
 */
public class ShaTuApp {
     /**
     * Property file located on the CLASSPATH, which is used to configure the LOGGER.
     */
    private static final String LOGGER_PROPERTIES = "/Logging.properties";

    /**
     * Events of interest occurring in this class are logged to this logger.
     */
    private static final Logger LOGGER = Logger.getLogger(ShaTuApp.class.getName());
    
    /**
     * Configure the LOGGER with the properties found in the LOGGER_PROPERTIES 
     * file found on the CLASSPATH.
     */
    static {
        final InputStream strm = 
            ShaTuApp.class.getResourceAsStream(LOGGER_PROPERTIES);
        
        try {
            LogManager.getLogManager().readConfiguration(strm);
        } catch (IOException e) {
        
            LOGGER.severe("Error loading ./logging.properties");
            LOGGER.severe(e.getMessage());
        }        
    }
    
    /**
     * Main entry point for the ShaTut application, which will display the UI.
     * 
     * @param args ignored
     */
    public static void main(String[] args) {
        LOGGER.info("ShaTuApp Initializing...:");
        
        // Initialize the logging properties from the logging properties files
        try {
            final InputStream strm = ShaTuApp.class.getResourceAsStream(LOGGER_PROPERTIES);
        
            LogManager.getLogManager().readConfiguration(strm);
            
            LOGGER.info("Message logging initialization completed.");
        } catch (IOException e) {
        
            LOGGER.severe("Error loading ./logging.properties");
            LOGGER.severe(e.getMessage());
        }      
        
        // Keep the warnings and errors in a size limited log file (SRS 3.4).
        // This comes after the configuration is read, which removes any handler
        // added earlier, and before the properties are loaded so that a missing
        // properties file is logged to the file as well.
        if (ErrorLogFile.install()) {
            LOGGER.log(Level.INFO, "Writing errors to {0}", ErrorLogFile.defaultDirectory());
        }

        // Initializes the application properties from, which also sets the locale.
        ResourceMgr.instance();
        
        LOGGER.info("ShaTu properties initialization completed.");
        
        System.out.println("Finished initializing");
        
        // Initialize the server and client separately
        try {
            startServer();
            startClient();
        } catch (InterruptedException ex) {
            Logger.getLogger(ShaTuApp.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            // The server could not get its port, so the client is never started.
            LOGGER.log(Level.SEVERE, "ShaTu server could not open port " + ShaTuServer.PORT, ex);
            showPortInUse();
            System.exit(1);
        }
    }

    /**
     * Starts the backend ShaTu socket server as a daemon thread.
     *
     * @throws IOException if the server's port cannot be opened, for example
     * when another copy of ShaTu is already using it
     */
    private static void startServer() throws InterruptedException, IOException {
        LOGGER.info(" Starting ShaTu Server (Tutoring Service)...");
        
        ShaTuServer server = new ShaTuServer();
        server.bind();

        Thread serverThread = new Thread(server, "ShaTuServer");
        serverThread.setDaemon(true);
        serverThread.start();

        waitForServerReady();
            
        LOGGER.info(" Server is running.");
    }

    /**
     * Initializes the GUI client and prompts the sign-in screen.
     */
    private static void startClient() {
        LOGGER.info(" Starting Client GUI...");

        // Forces the creation of the MainFrame singleton, which has the
        // side-effect of displaying the SplashPanel allowing the user to sign-in.
        MainFrame.instance();      
            
        LOGGER.info("ShaTu Initialization successful.");
    }

    /**
     * Tells the user that ShaTu cannot start because its port is taken. The
     * message is shown in a dialog on three lines, or logged on one line when
     * there is no display.
     */
    private static void showPortInUse() {
        String message = "ShaTu could not start because port " + ShaTuServer.PORT + " is already in use.\n"
                + "ShaTu may already be open. Use the window that is already open,\n"
                + "or close it and start ShaTu again.";

        if (GraphicsEnvironment.isHeadless()) {
            LOGGER.severe(message.replace('\n', ' '));
        } else {
            JOptionPane.showMessageDialog(null, message, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Wait briefly for the embedded server to accept connections; avoids fixed sleeps.
     */
    private static void waitForServerReady() throws InterruptedException {
        final int attempts = 5;
        final int backoffMillis = 200;

        for (int i = 0; i < attempts; i++) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("localhost", ShaTuServer.PORT), backoffMillis);
                return;
            } catch (IOException e) {
                Thread.sleep(backoffMillis);
            }
        }
        LOGGER.warning("Server readiness check timed out; continuing startup.");
    }
}