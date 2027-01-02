package net.sevenstars.api.config;

/*
 * Copyright (c) 2021 magistermaks
 * Slightly modified by Kaupenjoe 2021
 * Slightly modified by the MiddleEarth Mod Team 2024
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

import net.fabricmc.loader.api.FabricLoader;import net.sevenstars.api.SevenStarsApi;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SimpleConfig {

    private HashMap<String, String> config = new HashMap<>();
    private final ConfigRequest request;
    private boolean broken = false;
    private final Set<String> warnings = new HashSet<>();
    private static final String FILE_TYPE = ".toml";

    public static class ConfigRequest {

        private final File file;
        private final String filename;
        private ConfigProvider provider;

        private ConfigRequest(File file, String filename ) {
            this.file = file;
            this.filename = filename;
            this.provider = new ConfigProvider();
        }

        /**
         * Sets the default config provider, used to generate the
         * config if it's missing.
         *
         * @param provider default config provider
         * @return current config request object
         * @see ConfigProvider
         */
        public ConfigRequest provider( ConfigProvider provider ) {
            this.provider = provider;
            return this;
        }

        /**
         * Loads the config from the filesystem.
         *
         * @return config object
         * @see SimpleConfig
         */
        public SimpleConfig request() {
            return new SimpleConfig( this );
        }

        private String getConfig() {
            return provider.getContents() + "\n";
        }

    }

    /**
     * Creates new config request object, ideally `namespace`
     * should be the name of the mod id of the requesting mod
     *
     * @param filename - name of the config file
     * @return new config request object
     */
    public static ConfigRequest of( String filename ) {
        Path path = FabricLoader.getInstance().getConfigDir();
        return new ConfigRequest( path.resolve( filename + FILE_TYPE).toFile(), filename );
    }

    private void createConfig() throws IOException {

        // try creating missing files
        File parent = request.file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        // write default config data
        writeFile( request.getConfig() );

    }

    // Goes through a temporary file, a full disk would leave the config itself empty
    private void writeFile( String contents ) throws IOException {
        Path path = request.file.toPath();
        if( request.file.exists() ) {
            path = path.toRealPath(); // Moving over a link would replace the link
        }
        // Moving would also replace a write protected config
        boolean canReplace = Files.isWritable( path.getParent() ) && ( !request.file.exists() || Files.isWritable( path ) );
        if( canReplace && replaceFile( path, contents ) ) {
            return;
        }
        // A file mounted on its own can only be written in place
        Files.writeString( path, contents );
    }

    // False if the move failed. Throws if the temporary file can't be written, the config must not be touched then
    private boolean replaceFile( Path path, String contents ) throws IOException {
        Path temporary = path.resolveSibling( path.getFileName() + ".tmp" );
        try {
            Files.writeString( temporary, contents );
            try {
                Files.move( temporary, path, StandardCopyOption.ATOMIC_MOVE );
                return true;
            } catch (IOException e) {
                SevenStarsApi.LOGGER.logWarn( "Config '" + request.filename + "' can't be replaced, writing it in place: " + e );
                return false;
            }
        } finally {
            Files.deleteIfExists( temporary );
        }
    }

    private void loadConfig() throws IOException {
        try (Scanner reader = new Scanner(request.file, StandardCharsets.UTF_8)) {
            for( int line = 1; reader.hasNextLine(); line ++ ) {
                parseConfigEntry( reader.nextLine(), line );
            }
            // A read error, like text that isn't UTF-8, only ends the scan
            if( reader.ioException() != null ) {
                throw reader.ioException();
            }
        }
    }

    private void parseConfigEntry( String entry, int line ) {
        if( line == 1 && entry.startsWith("\uFEFF") ) { // Byte order mark, some Windows editors add it
            entry = entry.substring(1);
        }
        int comment = entry.indexOf('#');
        String setting = (comment < 0 ? entry : entry.substring(0, comment)).trim();
        if( setting.isEmpty() ) {
            return;
        }
        String[] parts = setting.split("=", 2);
        if( parts.length == 2 ) {
            config.put( parts[0].replaceAll("\\s", ""), parts[1].trim() );
        }else {
            broken = true;
            warn( "line " + line + " has no '=' and is ignored: " + setting );
        }
    }

    // Getters are asked again on every refresh, so each problem is logged once per reload
    private void warn( String problem ) {
        if( warnings.add(problem) ) {
            SevenStarsApi.LOGGER.logWarn( "Config '" + request.filename + "': " + problem );
        }
    }

    private void warnUnreadable( String key, String val, String expected ) {
        warn( key + "=" + val + " is not " + expected + ", using the default" );
    }

    private SimpleConfig(ConfigRequest request ) {
        this.request = request;
        String identifier = "Config '" + request.filename + "'";

        if( !request.file.exists() ) {
            SevenStarsApi.LOGGER.logInfoMsg( identifier + " is missing, generating default one..." );

            try {
                createConfig();
            } catch (IOException e) {
                SevenStarsApi.LOGGER.logError( identifier + " failed to generate!", e);
                broken = true;
            }
        }

        if( !broken ) {
            try {
                loadConfig();
            } catch (Exception e) {
                SevenStarsApi.LOGGER.logError( identifier + " failed to load!", e);
                broken = true;
            }
        }

    }

    /**
     * Queries a value from config, returns `null` if the
     * key does not exist.
     *
     * @return  value corresponding to the given key
     * @see     SimpleConfig#getOrDefault
     */
    @Deprecated
    public String get( String key ) {
        return config.get( key );
    }

    /**
     * Returns string value from config corresponding to the given
     * key, or the default string if the key is missing.
     *
     * @return  value corresponding to the given key, or the default value
     */
    public String getOrDefault( String key, String def ) {
        String val = get(key);
        return val == null ? def : val;
    }

    /**
     * Returns integer value from config corresponding to the given
     * key, or the default integer if the key is missing or invalid.
     *
     * @return  value corresponding to the given key, or the default value
     */
    public int getOrDefault( String key, int def ) {
        String val = get(key);
        if( val == null ) {
            return def;
        }
        try {
            return Integer.parseInt( val );
        } catch (NumberFormatException e) {
            warnUnreadable( key, val, "a whole number" );
            return def;
        }
    }

    /**
     * Returns boolean value from config corresponding to the given
     * key, or the default boolean if the key is missing or invalid.
     *
     * @return  value corresponding to the given key, or the default value
     */
    public boolean getOrDefault( String key, boolean def ) {
        String val = get(key);
        if( val == null ) {
            return def;
        }
        if( !val.equalsIgnoreCase("true") && !val.equalsIgnoreCase("false") ) {
            warnUnreadable( key, val, "true or false" );
            return def;
        }
        return val.equalsIgnoreCase("true");
    }

    /**
     * Returns double value from config corresponding to the given
     * key, or the default string if the key is missing or invalid.
     *
     * @return  value corresponding to the given key, or the default value
     */
    public double getOrDefault( String key, double def ) {
        String val = get(key);
        if( val == null ) {
            return def;
        }
        try {
            return Double.parseDouble( val );
        } catch (NumberFormatException e) {
            warnUnreadable( key, val, "a number" );
            return def;
        }
    }

    /**
     * Tells if the file could not be fully read, or if a value asked for
     * since the last reload was unreadable and its default is used instead
     *
     * @return true if there was any problem
     */
    public boolean isBroken() {
        return broken || !warnings.isEmpty();
    }

    /**
     * Writes the defaults over the config file and loads them. If that fails
     * the current values stay.
     *
     * @return true if the operation was successful
     */
    public boolean reset() {
        try {
            createConfig();
        } catch (IOException e) {
            SevenStarsApi.LOGGER.logError( "Config '" + request.filename + "' failed to reset!", e );
            return false;
        }
        reload();
        return !broken;
    }

    public void reload() {
        this.warnings.clear();
        readFile();
    }

    private void readFile() {
        HashMap<String, String> oldConfig = new HashMap<>(this.config);
        this.config.clear();
        this.broken = false;

        try {
            loadConfig();
        } catch (Exception e) {
            SevenStarsApi.LOGGER.logError("Config '" + this.request.filename + "' failed to reload!", e);
            this.broken = true;
            this.config = oldConfig;
        }
    }

    /**
     * Adds the keys missing from the config file and switches the comments of the previous
     * provider to the new one (e.g. after a language change). Everything else in the file stays.
     */
    public void refreshComments(ConfigProvider newProvider) {
        try {
            if (!this.request.file.exists()) {
                this.request.provider(newProvider);
                createConfig();
            }
            readFile();
            if (this.broken) {
                return;
            }

            String contents = Files.readString(this.request.file.toPath(), StandardCharsets.UTF_8);
            String existing = contents.replace("\r\n", "\n");
            String refreshed = translateComments(existing, this.request.provider.getComments(), newProvider.getComments());
            refreshed = addMissingKeys(refreshed, newProvider.getEntries());
            if (!refreshed.equals(existing)) {
                writeFile(contents.contains("\r\n") ? refreshed.replace("\n", "\r\n") : refreshed);
            }
            // Only now, the old comments are needed to find the ones in the file
            this.request.provider(newProvider);
        } catch (IOException e) {
            SevenStarsApi.LOGGER.logError("Config '" + this.request.filename + "' failed to refresh comments!", e);
        }
    }

    private static String translateComments(String text, List<String> oldComments, List<String> newComments) {
        for (int i = 0; i < oldComments.size(); i++) {
            if (!oldComments.get(i).equals(newComments.get(i))) {
                // Whole lines only, and some editors strip the spaces at the end
                Pattern oldComment = Pattern.compile("(?m)^" + Pattern.quote(oldComments.get(i).stripTrailing()) + "[ \\t]*$");
                text = oldComment.matcher(text).replaceAll(Matcher.quoteReplacement(newComments.get(i)));
            }
        }
        return text;
    }

    private String addMissingKeys(String text, Map<String, String> entries) {
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            if (!this.config.containsKey(entry.getKey())) {
                text += (text.endsWith("\n") ? "\n" : "\n\n") + entry.getValue();
            }
        }
        return text;
    }

}
