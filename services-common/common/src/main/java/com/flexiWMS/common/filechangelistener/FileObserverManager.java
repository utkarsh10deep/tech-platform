package com.flexiwms.common.filechangelistener;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class FileObserverManager {

    private final WatchService configWatcher;
    private final Map<String, FileChangeObserver> listeners = new ConcurrentHashMap<>();
    private static final Logger log = LogManager.getLogger(FileObserverManager.class);
    private static final FileObserverManager instance = new FileObserverManager();

    private FileObserverManager() {
        try {
            configWatcher = FileSystems.getDefault().newWatchService();
            ScheduledExecutorService executorService = Executors.newSingleThreadScheduledExecutor();
            executorService.scheduleWithFixedDelay(new ConfigurationWatcherTask(), 100, 100, TimeUnit.MILLISECONDS);
        } catch (IOException e) {
            throw new NonTransientException(e);
        }
    }

    public void addFileChangeListener(FileChangeObserver fileChangeObserver) {
        if (this.configWatcher != null) {
            try {
                if (!fileChangeObserver.fileToListen().isFile()) {
                    throw new IOException("Attempting to register non file. Please check path and register only a single file");
                } else {
                    var path = fileChangeObserver.fileToListen().toPath().getParent();
                    path.register(this.configWatcher,
                            StandardWatchEventKinds.ENTRY_CREATE,
                            StandardWatchEventKinds.ENTRY_DELETE,
                            StandardWatchEventKinds.ENTRY_MODIFY);
                    this.listeners.put(fileChangeObserver.fileToListen().getPath(), fileChangeObserver);
                    log.debug("Listener registered for path {}", path.toString());
                }
            } catch (IOException e) {
                throw new NonTransientException(e);
            }
        } else {
            log.error("File watcher service not initialized");
        }
    }

    public void removeFileChangeListener(String filePath) {
        this.listeners.remove(filePath);
    }

    public static FileObserverManager getInstance() {
        return instance;
    }

    private class ConfigurationWatcherTask implements Runnable {

        private final ExecutorService executor;

        private ConfigurationWatcherTask() {
            this.executor = Executors.newFixedThreadPool(5);
        }

        public void run() {
            if (configWatcher != null) {
                WatchKey key = configWatcher.poll();
                if (key != null) {
                    List<WatchEvent<?>> events = key.pollEvents();
                    for (Iterator<WatchEvent<?>> event = events.iterator(); event.hasNext(); ) {
                        var next = event.next();
                        Path dir = (Path) key.watchable();
                        Path fullPath = dir.resolve(next.context().toString());
                        var listener = listeners.getOrDefault(fullPath.toString(), null);
                        if (listener != null) {
                            executor.submit(listener::onFileUpdated);
                        } else {
                            log.error(() -> "File Observer Directory registered but not changed file");
                        }
                    }
                    key.reset();
                }
            }
        }
    }
}
