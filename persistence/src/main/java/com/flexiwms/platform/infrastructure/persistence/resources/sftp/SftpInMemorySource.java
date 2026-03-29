package com.flexiwms.platform.infrastructure.persistence.resources.sftp;

import net.schmizz.sshj.xfer.InMemorySourceFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

public class SftpInMemorySource extends InMemorySourceFile {

    private final byte[] data;
    private ByteArrayInputStream bais;

    public SftpInMemorySource(byte[] data) {
        this.data = data;
        this.bais = new ByteArrayInputStream(data);
    }

    @Override
    public String getName() {
        return null;
    }

    @Override
    public long getLength() {
        return data.length;
    }

    @Override
    public InputStream getInputStream() {
        return this.bais;
    }
}
