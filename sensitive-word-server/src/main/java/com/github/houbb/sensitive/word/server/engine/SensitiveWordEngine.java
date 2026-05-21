package com.github.houbb.sensitive.word.server.engine;

import com.github.houbb.sensitive.word.api.IWordResult;
import com.github.houbb.sensitive.word.bs.SensitiveWordBs;
import com.github.houbb.sensitive.word.server.dto.detect.EngineStatusResponse;
import com.github.houbb.sensitive.word.support.result.WordResultHandlers;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Component
public class SensitiveWordEngine {

    private final WordEntryLoader wordEntryLoader;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private volatile SensitiveWordBs sensitiveWordBs = SensitiveWordBs.newInstance().init();
    private volatile Map<String, WordMetadata> metadataMap = new LinkedHashMap<>();
    private volatile int denyWordCount;
    private volatile int allowWordCount;
    private volatile LocalDateTime loadedAt;
    private volatile String source = "default empty engine";

    public SensitiveWordEngine(WordEntryLoader wordEntryLoader) {
        this.wordEntryLoader = wordEntryLoader;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        reload();
    }

    public EngineStatusResponse reload() {
        EngineLoadSnapshot snapshot = wordEntryLoader.load();
        SensitiveWordBs next = SensitiveWordBs.newInstance()
                .wordDeny(snapshot::getDenyWords)
                .wordAllow(snapshot::getAllowWords)
                .init();

        Map<String, WordMetadata> nextMetadata = new LinkedHashMap<>();
        for (WordMetadata metadata : snapshot.getDenyMetadata()) {
            nextMetadata.put(metadata.getWord(), metadata);
        }

        lock.writeLock().lock();
        try {
            sensitiveWordBs.destroy();
            sensitiveWordBs = next;
            metadataMap = nextMetadata;
            denyWordCount = snapshot.getDenyWords().size();
            allowWordCount = snapshot.getAllowWords().size();
            loadedAt = LocalDateTime.now();
            source = snapshot.getSource();
            return status();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<IWordResult> findAllRaw(String text) {
        lock.readLock().lock();
        try {
            return sensitiveWordBs.findAll(text, WordResultHandlers.raw());
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean contains(String text) {
        lock.readLock().lock();
        try {
            return sensitiveWordBs.contains(text);
        } finally {
            lock.readLock().unlock();
        }
    }

    public WordMetadata metadata(String word) {
        if (word == null) {
            return null;
        }
        return metadataMap.get(word);
    }

    public void addDenyWord(String word, WordMetadata metadata) {
        addDenyWords(Collections.singletonList(word));
        if (metadata != null) {
            metadataMap.put(word, metadata);
        }
    }

    public void addDenyWords(Collection<String> words) {
        lock.writeLock().lock();
        try {
            sensitiveWordBs.addWord(words);
            denyWordCount += words == null ? 0 : words.size();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeDenyWords(Collection<String> words) {
        lock.writeLock().lock();
        try {
            sensitiveWordBs.removeWord(words);
            if (words != null) {
                for (String word : words) {
                    metadataMap.remove(word);
                }
                denyWordCount = Math.max(0, denyWordCount - words.size());
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void addAllowWords(Collection<String> words) {
        lock.writeLock().lock();
        try {
            sensitiveWordBs.addWordAllow(words);
            allowWordCount += words == null ? 0 : words.size();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeAllowWords(Collection<String> words) {
        lock.writeLock().lock();
        try {
            sensitiveWordBs.removeWordAllow(words);
            allowWordCount = Math.max(0, allowWordCount - (words == null ? 0 : words.size()));
        } finally {
            lock.writeLock().unlock();
        }
    }

    public EngineStatusResponse status() {
        EngineStatusResponse response = new EngineStatusResponse();
        response.setLoaded(loadedAt != null);
        response.setDenyWordCount(denyWordCount);
        response.setAllowWordCount(allowWordCount);
        response.setLoadedAt(loadedAt);
        response.setSource(source);
        return response;
    }
}
