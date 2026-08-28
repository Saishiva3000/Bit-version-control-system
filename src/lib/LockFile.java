package lib;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;

public class LockFile {

    private Path filePath;
    private Path lockPath;

    private FileChannel lock;

    public LockFile(Path filePath){
        this.filePath = filePath;
        this.lockPath = filePath.resolveSibling(
                filePath.getFileName() + ".lock"
        );
        this.lock = null;
    }

    public static class MissingParent extends RuntimeException{
        public MissingParent(String msg,Throwable cause){
            super(msg,cause);
        }
    }

    public static class NoPermission extends RuntimeException{
        public NoPermission(String msg,Throwable cause){
            super(msg,cause);
        }
    }

    public static class StaleLock extends RuntimeException{
        public StaleLock(String msg){
            super(msg);
        }
    }

    public boolean hold_for_update()  {
        if(lock != null){
            return true;
        }

        try {
            this.lock = FileChannel.open(
                    lockPath,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );
            return true;
        }
        catch (FileAlreadyExistsException e){
            return false;
        }
        catch (NoSuchFileException ex){
            throw new MissingParent(
                    "missing head",
                    ex
            );
        }
        catch (AccessDeniedException ex){
            throw new NoPermission(
                    "access denied to create lock file",
                    ex
            );
        }
        catch (IOException ex){
            throw new RuntimeException(ex);
        }
    }

    public void write(byte[] bytes) throws IOException {
        raiseOnStaleLock();
        lock.write(ByteBuffer.wrap(bytes));
    }

    public void commit() throws IOException {
        raiseOnStaleLock();
        lock.close();

        Files.move(
                lockPath,
                filePath,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
        );

        lock=null;
    }

    public void rollback() throws IOException {
        raiseOnStaleLock();
        lock.close();
        Files.delete(lockPath);
        lock =null;
    }

    public void raiseOnStaleLock(){
        if(lock == null){
            throw new StaleLock("try add file");
        }
    }

    public FileChannel getLock() {
        return lock;
    }
}
