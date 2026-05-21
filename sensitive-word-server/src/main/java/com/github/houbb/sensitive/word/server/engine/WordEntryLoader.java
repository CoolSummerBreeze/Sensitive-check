package com.github.houbb.sensitive.word.server.engine;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Component
public class WordEntryLoader {

    private static final String LIST_TYPE_DENY = "DENY";
    private static final String LIST_TYPE_ALLOW = "ALLOW";

    private final ApplicationContext applicationContext;

    public WordEntryLoader(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public EngineLoadSnapshot load() {
        Object provider = findProvider("WordEntryService");
        if (provider == null) {
            provider = findProvider("WordEntryRepository");
        }

        EngineLoadSnapshot snapshot = new EngineLoadSnapshot();
        if (provider == null) {
            snapshot.setSource("no WordEntryService/WordEntryRepository bean found");
            return snapshot;
        }

        snapshot.setSource(provider.getClass().getName());
        loadWords(provider, snapshot);
        loadEntries(provider, snapshot);
        return snapshot;
    }

    private Object findProvider(String simpleName) {
        Map<String, Object> beans = applicationContext.getBeansOfType(Object.class);
        for (Object bean : beans.values()) {
            if (bean.getClass().getName().endsWith(simpleName)) {
                return bean;
            }
            for (Class<?> iface : bean.getClass().getInterfaces()) {
                if (iface.getName().endsWith(simpleName)) {
                    return bean;
                }
            }
        }
        return null;
    }

    private void loadWords(Object provider, EngineLoadSnapshot snapshot) {
        addStrings(snapshot.getDenyWords(), invokeCollection(provider,
                "findEnabledDenyWords", "listEnabledDenyWords", "enabledDenyWords"));
        addStrings(snapshot.getAllowWords(), invokeCollection(provider,
                "findEnabledAllowWords", "listEnabledAllowWords", "enabledAllowWords"));
    }

    private void loadEntries(Object provider, EngineLoadSnapshot snapshot) {
        Collection<Object> denyEntries = invokeCollection(provider,
                "findEnabledDenyEntries", "listEnabledDenyEntries", "findEnabledDenyWordEntries");
        Collection<Object> allowEntries = invokeCollection(provider,
                "findEnabledAllowEntries", "listEnabledAllowEntries", "findEnabledAllowWordEntries");

        if (denyEntries.isEmpty() && allowEntries.isEmpty()) {
            Collection<Object> all = invokeCollection(provider, "findAll");
            for (Object entry : all) {
                if (isEnabled(entry)) {
                    String listType = stringValue(read(entry, "getListType", "listType"));
                    if (LIST_TYPE_DENY.equalsIgnoreCase(listType)) {
                        denyEntries.add(entry);
                    } else if (LIST_TYPE_ALLOW.equalsIgnoreCase(listType)) {
                        allowEntries.add(entry);
                    }
                }
            }
        }

        for (Object entry : denyEntries) {
            WordMetadata metadata = toMetadata(entry);
            if (hasText(metadata.getWord())) {
                snapshot.getDenyMetadata().add(metadata);
                if (!snapshot.getDenyWords().contains(metadata.getWord())) {
                    snapshot.getDenyWords().add(metadata.getWord());
                }
            }
        }

        for (Object entry : allowEntries) {
            String word = stringValue(read(entry, "getWord", "word"));
            if (hasText(word) && !snapshot.getAllowWords().contains(word)) {
                snapshot.getAllowWords().add(word);
            }
        }
    }

    private Collection<Object> invokeCollection(Object target, String... methodNames) {
        for (String methodName : methodNames) {
            Object result = invoke(target, methodName);
            if (result instanceof Collection) {
                return new ArrayList<Object>((Collection<?>) result);
            }
        }
        return new ArrayList<Object>();
    }

    private Object invoke(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            method.setAccessible(true);
            return method.invoke(target);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Object read(Object target, String... methodNames) {
        for (String methodName : methodNames) {
            Object value = invoke(target, methodName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private boolean isEnabled(Object entry) {
        Object enabled = read(entry, "getEnabled", "isEnabled", "enabled");
        return enabled == null || Boolean.TRUE.equals(enabled) || "true".equalsIgnoreCase(String.valueOf(enabled))
                || "1".equals(String.valueOf(enabled));
    }

    private WordMetadata toMetadata(Object entry) {
        WordMetadata metadata = new WordMetadata();
        metadata.setWord(stringValue(read(entry, "getWord", "word")));
        metadata.setCategory(stringValue(read(entry, "getCategory", "category")));
        metadata.setReplacement(stringValue(read(entry, "getReplacement", "replacement")));
        metadata.setReason(stringValue(read(entry, "getReason", "reason")));
        metadata.setTags(parseTags(stringValue(read(entry, "getTags", "tags"))));
        return metadata;
    }

    private void addStrings(List<String> target, Collection<?> source) {
        for (Object item : source) {
            String value = stringValue(item);
            if (hasText(value) && !target.contains(value)) {
                target.add(value);
            }
        }
    }

    private List<String> parseTags(String tags) {
        List<String> results = new ArrayList<>();
        if (!hasText(tags)) {
            return results;
        }
        String cleaned = tags.trim();
        if (cleaned.startsWith("[") && cleaned.endsWith("]")) {
            cleaned = cleaned.substring(1, cleaned.length() - 1);
        }
        String[] parts = cleaned.split("[,，]");
        for (String part : parts) {
            String tag = part.trim();
            if (tag.startsWith("\"") && tag.endsWith("\"") && tag.length() > 1) {
                tag = tag.substring(1, tag.length() - 1);
            }
            if (hasText(tag)) {
                results.add(tag);
            }
        }
        return results;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }

    private boolean hasText(String value) {
        return value != null && value.trim().length() > 0;
    }
}
