package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import net.schmizz.sshj.xfer.InMemoryDestFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class SftpInMemoryDestination extends InMemoryDestFile {

    private final ByteArrayOutputStream baos;

    public SftpInMemoryDestination() {
        this.baos = new ByteArrayOutputStream();
    }

    @Override
    public long getLength() {
        return baos.size();
    }

    @Override
    public OutputStream getOutputStream() throws IOException {
        return baos;
    }

    @Override
    public OutputStream getOutputStream(boolean append) throws IOException {
        if (!append) {
            baos.reset();
        }
        return baos;
    }

    public byte[] getByteArray() {
        return baos.toByteArray();
    }
}
