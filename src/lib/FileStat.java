package lib;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.util.concurrent.TimeUnit;

public class FileStat {

    private long ctime;
    private long ctimeNsec;

    private long mtime;
    private long mtimeNsec;

    private int dev;
    private int ino;

    private boolean executable;

    private int uid;
    private int gid;

    private long size;

    public FileStat(Path path) throws IOException {
        BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);

        FileTime time = attr.creationTime();
        long nanos = time.to(TimeUnit.NANOSECONDS);
        this.ctime = nanos/1_000_000_000L;
        this.ctimeNsec = nanos % 1_000_000_000L;

        time = attr.lastModifiedTime();
        nanos = time.to(TimeUnit.NANOSECONDS);
        this.mtime = nanos/1_000_000_000L;
        this.mtimeNsec = nanos % 1_000_000_000L;

        this.dev = 0;
        this.ino = 0;
        this.uid = 0;
        this.gid = 0;

        size = attr.size();

        PosixFileAttributeView view = Files.getFileAttributeView(path, PosixFileAttributeView.class);
        this.executable = view != null
                && view.readAttributes().permissions().contains(PosixFilePermission.OWNER_EXECUTE);
    }

    public long getCtime() {
        return ctime;
    }

    public long getCtimeNsec() {
        return ctimeNsec;
    }

    public long getMtime() {
        return mtime;
    }

    public long getMtimeNsec() {
        return mtimeNsec;
    }

    public int getDev() {
        return dev;
    }

    public int getIno() {
        return ino;
    }

    public boolean isExecutable() {
        return executable;
    }

    public int getUid() {
        return uid;
    }

    public int getGid() {
        return gid;
    }

    public long getSize() {
        return size;
    }
}
