package net.sevenstars.api.config;

import com.mojang.datafixers.util.Pair;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ConfigProvider {
    public static final String COMMENT_PREFIX = "# ";
    public static final String SECTION_PREFIX = "# ";
    public static final String VALUE_PREFIX = "    ";

    private String configContents = "";
    // Comments since the last line jump or key
    private String keyComments = "";
    private final List<String> comments = new ArrayList<>();
    private final Map<String, String> entries = new LinkedHashMap<>();

    public void addLineJump(){
        configContents += "\n";
        keyComments = "";
    }

    public void addComment(String comment){
        addCommentText(COMMENT_PREFIX + comment + " ");
    }

    public void addSection(String sectionName) {
        addCommentText(SECTION_PREFIX + sectionName + " ");
    }

    public void addDescription(String comment){
        addCommentText(VALUE_PREFIX + COMMENT_PREFIX + comment + " ");
    }

    private void addCommentText(String comment) {
        comments.add(comment);
        configContents += comment + "\n";
        keyComments += comment + "\n";
    }

    public void addKeyValuePair(Pair<String, ?> keyValuePair, String acceptedValues) {
        addDescription("Accept values: " + acceptedValues + " | Default: " + keyValuePair.getSecond());
        String line = VALUE_PREFIX + keyValuePair.getFirst() + "=" + keyValuePair.getSecond() + "\n";
        configContents += line;
        entries.put(keyValuePair.getFirst(), keyComments + line);
        keyComments = "";
    }

    public String getContents() {
        return configContents;
    }

    // One element per add call, a translation can span several lines
    public List<String> getComments() {
        return comments;
    }

    // Each key with its comments and its default
    public Map<String, String> getEntries() {
        return entries;
    }
}