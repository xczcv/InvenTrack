package kursach.controller;

import javafx.scene.Node;

import java.util.LinkedHashMap;
import java.util.Map;

public class MainController {
    private final Map<String, Node> sections = new LinkedHashMap<>();

    public void registerSection(String key, Node content) {
        sections.put(key, content);
    }

    public Node getSection(String key) {
        return sections.get(key);
    }

    public String getDefaultSectionKey() {
        return sections.keySet().stream().findFirst().orElse("");
    }
}
