package com.flexiwms.common.filechangelistener;

import java.io.File;

public interface FileChangeObserver {
    void onFileUpdated();
    File fileToListen();
}
