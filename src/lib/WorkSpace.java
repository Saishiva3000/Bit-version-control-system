package lib;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.List;
import java.util.Set;

public class WorkSpace {

    public Set<String> Ignores = Set.of(
            ".","..",".bit"
    );

    private Path root;

    public WorkSpace(Path root) {
        this.root = root;
    }

    public List<Path> listFiles(Path... paths ) throws IOException {
        Path targetedPath = paths.length>0 ? paths[0] : root;
        return Files.walk(targetedPath)
                .filter(Files::isRegularFile)
                .filter(path -> path.startsWith(root.resolve(".bit")))
                .map(path -> root.relativize(path))
                .toList();
   }

   public byte[] readFile(Path path) throws IOException {
        return Files.readAllBytes(path);
   }

   public Set<PosixFilePermission> statFile(Path path) throws IOException {
        return Files.getPosixFilePermissions(path);
   }
}
