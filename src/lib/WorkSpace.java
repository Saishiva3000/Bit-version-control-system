package lib;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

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
        try (Stream<Path> files = Files.walk(targetedPath)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(path -> !path.startsWith(root.resolve(".bit")))
                    .map(path -> root.relativize(path))
                    .toList();
        }
   }

   public byte[] readFile(Path path) throws IOException {
        return Files.readAllBytes(path);
   }
}
