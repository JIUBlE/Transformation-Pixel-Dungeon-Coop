package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Minimal no-rendering runtime. One isolated authority per JVM, not a GUI backend. */
public final class CoopHeadlessRuntime {
    private CoopHeadlessRuntime() {}

    /** The explicitly installed cooperative backend exists before native
     * Hero/Bag checkpoint decoding can attach a CoopParty. A regular
     * single-player or other headless backend does not use these files. */
    public static boolean isAuthorityRuntime(){return Gdx.app==null&&Gdx.files instanceof LocalFiles;}

    public static void initialize(Path assets, Path roomDirectory, String version, int versionCode) throws IOException {
        if (Gdx.app != null || Gdx.files != null || Gdx.gl != null)
            throw new IllegalStateException("Headless authority requires a fresh JVM");
        Path assetRoot = assets.toRealPath();
        if (!java.nio.file.Files.isDirectory(assetRoot)) throw new IOException("Missing asset directory");
        Path roomRoot = java.nio.file.Files.createDirectories(roomDirectory).toRealPath();
        if (roomRoot.startsWith(assetRoot) || assetRoot.startsWith(roomRoot))
            throw new IOException("Assets and isolated room storage must be separate");
        Gdx.files = new LocalFiles(assetRoot, roomRoot);
        GameSettings.set(new MemoryPreferences());
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute, roomRoot.toString() + "/");
        Game.version = version;
        Game.versionCode = versionCode;
        Messages.setup(Languages.CHI_SMPL);
        // A room restored in a fresh JVM never calls Dungeon.init/Badges.reset.
        // Load the isolated room's badge catalog before any native unlock check.
        Badges.loadGlobal();
    }

    private static final class LocalFiles implements Files {
        private final Path assets, room;
        LocalFiles(Path assets, Path room) { this.assets = assets; this.room = room; }
        private FileHandle handle(Path root, String name) {
            Path path = root.resolve(name).normalize();
            if (!path.startsWith(root)) throw new IllegalArgumentException("Path outside authority storage");
            return new FileHandle(path.toFile());
        }
        @Override public FileHandle getFileHandle(String path, FileType type) {
            switch (type) {
                case Classpath: return classpath(path);
                case Internal: return internal(path);
                case External: return external(path);
                case Absolute: return absolute(path);
                case Local: return local(path);
                default: throw new IllegalArgumentException("Unsupported file type");
            }
        }
        @Override public FileHandle classpath(String path) { return handle(assets, path); }
        @Override public FileHandle internal(String path) { return handle(assets, path); }
        @Override public FileHandle absolute(String path) { return handle(room, path); }
        @Override public FileHandle local(String path) { return handle(room, path); }
        @Override public FileHandle external(String path) { throw new UnsupportedOperationException("External storage disabled"); }
        @Override public String getExternalStoragePath() { return ""; }
        @Override public boolean isExternalStorageAvailable() { return false; }
        @Override public String getLocalStoragePath() { return room.toString() + "/"; }
        @Override public boolean isLocalStorageAvailable() { return true; }
    }

    private static final class MemoryPreferences implements Preferences {
        private final Map<String, Object> values = new HashMap<>();
        private Preferences value(String key, Object value) { values.put(key, value); return this; }
        @Override public Preferences putBoolean(String key, boolean value) { return value(key, value); }
        @Override public Preferences putInteger(String key, int value) { return value(key, value); }
        @Override public Preferences putLong(String key, long value) { return value(key, value); }
        @Override public Preferences putFloat(String key, float value) { return value(key, value); }
        @Override public Preferences putString(String key, String value) { return value(key, value); }
        @Override public Preferences put(Map<String, ?> map) { values.putAll(map); return this; }
        @Override public boolean getBoolean(String key) { return getBoolean(key, false); }
        @Override public int getInteger(String key) { return getInteger(key, 0); }
        @Override public long getLong(String key) { return getLong(key, 0L); }
        @Override public float getFloat(String key) { return getFloat(key, 0f); }
        @Override public String getString(String key) { return getString(key, ""); }
        @Override public boolean getBoolean(String key, boolean fallback) { return (Boolean) values.getOrDefault(key, fallback); }
        @Override public int getInteger(String key, int fallback) { return (Integer) values.getOrDefault(key, fallback); }
        @Override public long getLong(String key, long fallback) { return (Long) values.getOrDefault(key, fallback); }
        @Override public float getFloat(String key, float fallback) { return (Float) values.getOrDefault(key, fallback); }
        @Override public String getString(String key, String fallback) { return (String) values.getOrDefault(key, fallback); }
        @Override public Map<String, ?> get() { return new HashMap<>(values); }
        @Override public boolean contains(String key) { return values.containsKey(key); }
        @Override public void clear() { values.clear(); }
        @Override public void remove(String key) { values.remove(key); }
        @Override public void flush() { /* Authority defaults are intentionally not persisted. */ }
    }
}
