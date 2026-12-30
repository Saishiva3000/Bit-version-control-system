package bin;//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by Fernflower decompiler)
//

import lib.DataSource;
import lib.*;
import lib.database.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

public class Bit {
    public static void main(String[] args) throws IOException, NoSuchAlgorithmException {
         Path rootPath = Paths.get("").toAbsolutePath();
         Path bitPath = rootPath.resolve(".bit");
         WorkSpace workSpace = new WorkSpace(rootPath);
         DataSource dataSource = new DataSource(bitPath.resolve("objects"));
         Index index = new Index(bitPath.resolve("index"));
        if (args.length == 0) {
            System.out.println("bin.Bit : No options specified");
            System.exit(1);
        }

        switch (args[0]) {
            case "init":
                Path projectDir;
                if (args.length >= 2) {
                    projectDir = Paths.get(args[1]).toAbsolutePath()
                            .normalize();
                } else {
                    projectDir = Paths.get("").toAbsolutePath();
                }

                Path bitDir = projectDir.resolve(".bit");

                try {
                    Path objects = Files.createDirectories(bitDir.resolve("objects"));
                    Path refs = Files.createDirectories(bitDir.resolve("refs"));
                } catch (IOException exception) {
                    if(exception instanceof AccessDeniedException){
                        System.err.println("fatal AccessDenied" + exception.getMessage());
                    }
                    System.exit(1);
                }

                System.out.println(".bit initialized");
                System.exit(0);
                break;

            case "add":

                try {
                    if(!index.loadForUpdate()){
                        System.err.println("fatal: could not lock the index, another bit process may be running");
                        System.exit(1);
                    }
                    for(int i=1;i<args.length;i++){
                        Path path = Paths.get(args[i])
                                .toAbsolutePath()
                                .normalize();
                        for(Path pathname : workSpace.listFiles(path)){
                            byte[] data = workSpace.readFile(rootPath.resolve(pathname));

                            Blob blob = new Blob(data);
                            dataSource.store(blob);
                            index.add(pathname,blob.getObjectId());
                        }
                    }
                    index.writeUpdates();
                } catch (NoSuchFileException e) {
                    index.rollback();
                    System.err.println("fatal: no such file " + e.getMessage());
                    System.exit(1);
                } finally {
                    index.rollback();
                }

                break;
            case "commit":
                Path root = Paths.get("").toAbsolutePath();
                Path bit = root.resolve(".bit");
                Path objects = bit.resolve("objects");
                index.load();

                Tree rootTree = Tree.build(index.blobEntries());
                rootTree.traverse(tree-> {
                    try {
                        dataSource.store(tree);
                    } catch (NoSuchAlgorithmException e) {
                        System.err.println("Hashing algorithm not found");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
                String authorName = System.getenv("GIT_AUTHOR_NAME");
                String authorEmail = System.getenv("GIT_AUTHOR_EMAIL");

                Refs refs = new Refs(bit);
                Author author = new Author(
                        authorName,
                        authorEmail,
                        Instant.now()
                );

                String message = new String(
                        System.in.readAllBytes(),
                        StandardCharsets.UTF_8
                );
                String parent = refs.readHead();
                if(parent == null){
                    Commit commit = new Commit(
                            rootTree.getObjectId(),
                            null,
                            author,
                            message
                    );

                    dataSource.store(commit);

                    Path head = bit.resolve("HEAD");
                    Files.writeString(
                            head,
                            commit.getObjectId() + System.lineSeparator(),
                            StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING
                    );

                    System.out.println(
                            "[ rootcommit - "
                                    + commit.getObjectId()
                                    + "]"
                                    +message.lines().findFirst().orElse("")
                    );
                }
                else {
                    Commit commit = new Commit(
                            rootTree.getObjectId(),
                            parent,
                            author,
                            message
                    );

                    dataSource.store(commit);
                    refs.updateHead(commit.getObjectId());
                    System.out.println(
                            "[ commit - "
                                    + commit.getObjectId()
                                    + "]"
                                    + message.lines().findFirst().orElse("")
                    );
                }
            break;

            default:
                System.out.println("Unknown cmd");
                System.exit(1);
        }
    }
}