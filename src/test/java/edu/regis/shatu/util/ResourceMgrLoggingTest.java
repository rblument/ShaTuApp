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
package edu.regis.shatu.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

/**
 * Checks that a properties file that is missing is logged, at a level that
 * isn't filtered out. (It was logged at Level.ALL, which is the lowest level,
 * so the INFO root logger dropped it.)
 */
class ResourceMgrLoggingTest {

    @Test
    void aMissingPropertiesFileIsLogged() throws Exception {
        // The logger ResourceMgr logs to
        Logger logger = Logger.getLogger("ResourceMgr.class");
        List<LogRecord> published = new ArrayList<>();

        // Like a real handler, this only sees records the logger lets through
        Handler capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                published.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };

        logger.addHandler(capture);

        try {
            Method loadProps = ResourceMgr.class.getDeclaredMethod("loadProps", String.class);
            loadProps.setAccessible(true);
            loadProps.invoke(ResourceMgr.instance(), "/no-such-file.properties");
        } finally {
            logger.removeHandler(capture);
        }

        assertEquals(1, published.size(), "the missing file was not logged");

        LogRecord record = published.get(0);

        assertTrue(record.getMessage().startsWith("PropertyMgr-ERR_100"), record.getMessage());
        assertTrue(record.getLevel().intValue() >= Level.WARNING.intValue(), "level is " + record.getLevel());
        assertTrue(logger.isLoggable(record.getLevel()), record.getLevel() + " is filtered out by the logger");
        assertTrue(Logger.getLogger("").isLoggable(record.getLevel()), record.getLevel() + " is filtered out by the root logger");
    }
}
