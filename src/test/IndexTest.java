package test;

import exceptions.InvalidIndexException;
import lib.Index;
import lib.database.Entry;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class IndexTest {

    public static void main(String[] args) throws Exception {
        savesAndReloadsEntries();
        replacesFileWithDirectory();
        rejectsCorruptedIndex();
        releasesLockWhenNothingChanged();
        System.out.println("All index tests passed");
    }

    private static void savesAndReloadsEntries() throws Exception {
        Path dir = Files.createTempDirectory("bit-test");
        Path indexPath = dir.resolve("index");
        List<String> expected = new ArrayList<>();

        Index index = new Index(indexPath);
        check(index.loadForUpdate(), "index should be locked");
        for (int i = 1; i <= 20; i++) {
            Path file = Files.writeString(dir.resolve("f".repeat(i)), "x".repeat(i * 100));
            String objectId = String.format("%040x", i);
            index.add(file, objectId);
            expected.add(file + " " + objectId);
        }
        index.writeUpdates();

        check(describe(reload(indexPath)).equals(expected), "reloaded entries should match saved entries");
    }

    private static void replacesFileWithDirectory() throws Exception {
        Path dir = Files.createTempDirectory("bit-test");
        Path indexPath = dir.resolve("index");
        String objectId = "a".repeat(40);

        Path name = dir.resolve("name");
        Files.writeString(name, "file");
        Index index = new Index(indexPath);
        index.loadForUpdate();
        index.add(name, objectId);
        index.writeUpdates();

        Files.delete(name);
        Files.createDirectory(name);
        Path child = Files.writeString(name.resolve("child"), "file");
        index.loadForUpdate();
        index.add(child, objectId);
        index.writeUpdates();

        check(describe(reload(indexPath)).equals(List.of(child + " " + objectId)), "directory should replace file");
    }

    private static void rejectsCorruptedIndex() throws Exception {
        Path dir = Files.createTempDirectory("bit-test");
        Path indexPath = dir.resolve("index");
        Path file = Files.writeString(dir.resolve("file"), "file");

        Index index = new Index(indexPath);
        index.loadForUpdate();
        index.add(file, "b".repeat(40));
        index.writeUpdates();

        byte[] bytes = Files.readAllBytes(indexPath);
        bytes[bytes.length - 1] ^= 1;
        Files.write(indexPath, bytes);

        boolean rejected = false;
        try {
            reload(indexPath);
        } catch (InvalidIndexException e) {
            rejected = true;
        }
        check(rejected, "corrupted index should be rejected");
    }

    private static void releasesLockWhenNothingChanged() throws Exception {
        Path dir = Files.createTempDirectory("bit-test");
        Index index = new Index(dir.resolve("index"));
        index.loadForUpdate();
        index.writeUpdates();
        check(!Files.exists(dir.resolve("index.lock")), "lock should be released");
    }

    private static Index reload(Path indexPath) throws Exception {
        Index index = new Index(indexPath);
        index.load();
        return index;
    }

    private static List<String> describe(Index index) {
        return index.blobEntries().stream()
                .map((Entry entry) -> entry.getName() + " " + entry.getObjectId())
                .toList();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
