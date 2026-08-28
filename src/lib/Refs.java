package lib;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Refs {

    private Path gitPath;

    public Refs(Path gitPath) {
        this.gitPath = gitPath;
    }

    public static class LockDenied extends RuntimeException{
        public LockDenied(String msg){
            super(msg);
        }
    }

    public void updateHead(String commitId) throws IOException {
        LockFile lockFile = new LockFile(this.getHeadPath());
        if(!lockFile.hold_for_update()){
            throw new LockDenied(
                    "could not secure the lock on file - "
                    + this.getHeadPath()
            );
        }

        lockFile.write((commitId+System.lineSeparator()).getBytes());
        lockFile.commit();

    }

    public String readHead() throws IOException {
        if(Files.exists(this.getHeadPath())){
            return Files.readString(this.getHeadPath()).strip();
        }

        return null;
    }

    private Path getHeadPath(){
        return gitPath.resolve("HEAD");
    }
}
