package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SftpInMemoryXferTest {

    @Test
    void sftpInMemorySource_lengthAndStream() throws Exception {
        byte[] data = "hello".getBytes(StandardCharsets.UTF_8);
        SftpInMemorySource src = new SftpInMemorySource(data);
        assertEquals(data.length, src.getLength());
        assertArrayEquals(data, src.getInputStream().readAllBytes());
    }

    @Test
    void sftpInMemoryDestination_collectsBytes() throws Exception {
        SftpInMemoryDestination dest = new SftpInMemoryDestination();
        assertEquals(0, dest.getLength());
        try (OutputStream out = dest.getOutputStream(false)) {
            out.write("ab".getBytes(StandardCharsets.UTF_8));
        }
        assertArrayEquals("ab".getBytes(StandardCharsets.UTF_8), dest.getByteArray());
        assertEquals(2, dest.getLength());
    }

    @Test
    void sftpInMemoryDestination_appendMode_resetsWhenNotAppend() throws Exception {
        SftpInMemoryDestination dest = new SftpInMemoryDestination();
        try (OutputStream out = dest.getOutputStream(false)) {
            out.write("x".getBytes(StandardCharsets.UTF_8));
        }
        try (OutputStream out2 = dest.getOutputStream(false)) {
            out2.write("y".getBytes(StandardCharsets.UTF_8));
        }
        assertArrayEquals("y".getBytes(StandardCharsets.UTF_8), dest.getByteArray());
    }
}
