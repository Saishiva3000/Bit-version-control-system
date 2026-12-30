package lib;

import exceptions.InvalidIndexException;
import lib.database.Entry;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

public class Index {
    private final int VERSION_NUMBER = 2;
    private final int HEADER_SIZE = 12;
    private final int ENTRY_BLOCK = 8;
    private final int ENTRY_MIN_SIZE = 64;
    private final String SIGNATURE = "DIRC";


    private Map<String,Entry> entries;
    private LockFile lockFile;
    private MessageDigest digest;
    private Path path;
//    tells us whether the index changed if false working tree is clean , we change to true when index is added with something
    private boolean changed;

    public Index(Path indexPath) {
        this.path = indexPath;
        this.lockFile = new LockFile(indexPath);
        clear();
    }








    public static class Entry{
        private long ctime;
        private long ctimeNsec;

        private long mtime;
        private long mtimeNsec;

        private int dev;
        private int ino;

        private int mode;

        private long uid;
        private long gid;

        private long size;
        private short flags;

        private String objectId;
        private Path  path;

        private static final int REGULAR_MODE = 0100644;
        private static final int EXECUTABLE_MODE = 0100755;
        private final long MAX_PATH_SIZE = 0xFFF;

        public Entry(String objectId, Path path, FileStat stat){
            this.ctime = stat.getCtime();
            this.ctimeNsec = stat.getCtimeNsec();
            this.mtime = stat.getMtime();
            this.mtimeNsec = stat.getMtimeNsec();

//            understand this , u kept it 0 because u are using windows
            this.dev = stat.getDev();
            this.ino = stat.getIno();
            this.uid = stat.getUid();
            this.gid = stat.getGid();

            this.size = stat.getSize();
            this.objectId = objectId;
            this.path = path;

            this.mode = stat.isExecutable()
                    ? EXECUTABLE_MODE
                    : REGULAR_MODE;

//            u can remove this , as u use null terminator
            this.flags = (short) Math.min(pathBytes().length,MAX_PATH_SIZE);
        }

        public Entry(long ctime, long ctimeNsec, long mtime, long mtimeNsec,
                     int dev, int ino, int mode, long uid, long gid, long size,
                     short flags, String objectId, Path path) {
            this.ctime = ctime;
            this.ctimeNsec = ctimeNsec;
            this.mtime = mtime;
            this.mtimeNsec = mtimeNsec;
            this.dev = dev;
            this.ino = ino;
            this.mode = mode;
            this.uid = uid;
            this.gid = gid;
            this.size = size;
            this.flags = flags;
            this.objectId = objectId;
            this.path = path;
        }

        private byte[] toBytes() throws IOException {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            DataOutputStream stream = new DataOutputStream(outputStream);

            stream.writeInt((int)ctime);
            stream.writeInt((int)ctimeNsec);
            stream.writeInt((int)mtime);
            stream.writeInt((int)mtimeNsec);
            stream.writeInt(dev);
            stream.writeInt(ino);
            stream.writeInt(mode);
            stream.writeInt((int)uid);
            stream.writeInt((int)gid);

            stream.writeInt((int)size);
            stream.write(hexToBytes(objectId));
            stream.writeShort(flags);
            stream.write(pathBytes());

            stream.writeByte(0);
            while (outputStream.size() % 8 !=0 ){
                stream.writeByte(0);
            }

            return outputStream.toByteArray();
        }

        private String pathName(){
            return path.toString().replace(File.separatorChar,'/');
        }

        private byte[] pathBytes(){
            return pathName().getBytes(StandardCharsets.UTF_8);
        }

        private byte[] hexToBytes(String hex){
            byte[] result = new byte[hex.length()/2];

            for (int i=0 ; i<hex.length();i+=2){
                result[i/2] = (byte) Integer.parseInt(
                        hex.substring(i,i+2),
                        16
                );
            }
            return result;
        }

        public static Entry parseEntry(byte[] entry){
            int ctime = ByteBuffer
                    .wrap(entry,0,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int ctimeNsec = ByteBuffer
                    .wrap(entry,4,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int mtime = ByteBuffer
                    .wrap(entry,8,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int mtimeNsec = ByteBuffer
                    .wrap(entry,12,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int dev = ByteBuffer
                    .wrap(entry,16,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int ino = ByteBuffer
                    .wrap(entry,20,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int mode = ByteBuffer
                    .wrap(entry,24,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int uid = ByteBuffer
                    .wrap(entry,28,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            int gid = ByteBuffer
                    .wrap(entry,32,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();

            int size = ByteBuffer
                    .wrap(entry,36,4)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getInt();
            String objectId = HexFormat.of().formatHex(
                    entry,
                    40,
                    60
            );

            short flags = ByteBuffer
                    .wrap(entry,60,2)
                    .order(ByteOrder.BIG_ENDIAN)
                    .getShort();

            int pathEnd = 62;
            while (entry[pathEnd] != 0){
                pathEnd++;
            }

            Path pathname = Path.of(
                    new String(
                            entry,
                            62,
                            pathEnd - 62,
                            StandardCharsets.UTF_8
                    )
            );
            return new Entry(
                    ctime,
                    ctimeNsec,
                    mtime,
                    mtimeNsec,
                    dev,
                    ino,
                    mode,
                    uid,
                    gid,
                    size,
                    flags,
                    objectId,
                    pathname
                    );
        }
    }










    public static class CheckSum{

        private FileChannel channel;
        private MessageDigest digest;
        private final int CHECK_SUM_SIZE = 20;

        public CheckSum(FileChannel channel) throws NoSuchAlgorithmException {
            this.channel = channel;
            this.digest = MessageDigest.getInstance("SHA-1");
        }

        public byte[] read(int size) throws IOException {
            byte[] data = readFully(size);
            digest.update(data);
            return data;
        }

        private byte[] readFully(int size) throws IOException {
            ByteBuffer buffer = ByteBuffer.allocate(size);
            while (buffer.hasRemaining()){
                if(channel.read(buffer) == -1){
                    throw new EOFException("Unexpected end of file exception while reading index");
                }
            }
            return buffer.array();
        }

        public void verifyCheckSum() throws IOException {
            byte[] storedChecksum = readFully(CHECK_SUM_SIZE);

            byte[] calculatedCheckSum = digest.digest();
            if(!Arrays.equals(storedChecksum,calculatedCheckSum)){
                throw new InvalidIndexException("check sum does not match value on the disk");
            }
        }

        public void write(ByteBuffer buffer) throws IOException {
            channel.write(buffer);
            digest.update(buffer.array());
        }

        public void writeChecksum() throws IOException {
            channel.write(ByteBuffer.wrap(digest.digest()));
        }
    }










    public void add(Path path, String objectId) throws IOException {
        FileStat stat = new FileStat(path);
        Entry entry = new Entry(objectId,path,stat);
        discardConflicts(entry);
        store_entry(entry);
        changed = true;
    }

//    waiting for lock to read the index to avoid corrupted data
//    without lock scenario :
//    p1--->reads---> ab(index entries)--->writes c entry ---> abc (index entries)
//    p2--->reads--->ab--->writes d entry ---> abd
//    if p1 finishes first then the p2 over writes the data of the p1 in index and the p1 work
//    is lost so apply lock before reading itself
    public boolean loadForUpdate() throws NoSuchAlgorithmException, IOException {

        if(lockFile.hold_for_update()){
            load();
            return true;
        }
        return false;
    }

    public void load() throws NoSuchAlgorithmException, IOException {
        clear();
        try (FileChannel channel = openIndexFile()) {
            if(channel != null){
                CheckSum reader = new CheckSum(channel);
                int noOfEntries = readHeader(reader);
                readEntries(reader,noOfEntries);
                reader.verifyCheckSum();
            }
        }
    }

    private FileChannel openIndexFile() {

        try {
            return FileChannel.open(
                    path,
                    StandardOpenOption.READ
            );
        } catch (NoSuchFileException e) {
             return null;
        }catch (IOException e){
            throw new RuntimeException(e);
        }
    }

    public void writeUpdates() throws NoSuchAlgorithmException, IOException {

        if(!changed){
            lockFile.rollback();
            return ;
        }
        CheckSum writer = new CheckSum(lockFile.getLock());
        ByteBuffer header = createHeader();
        writer.write(header);

        for(Entry entry : entries.values()){
            byte[] entryData = entry.toBytes();
            writer.write(ByteBuffer.wrap(entryData));
        }
        writer.writeChecksum();
        lockFile.commit();
        changed = false;
    }

    public void rollback() throws IOException {
        if(lockFile.getLock() != null){
            lockFile.rollback();
        }
    }

    private ByteBuffer createHeader() {
        ByteBuffer buffer = ByteBuffer.allocate(12);
        buffer.put(SIGNATURE.getBytes(StandardCharsets.US_ASCII));
        buffer.putInt(VERSION_NUMBER);
        buffer.putInt(entries.size());
        buffer.flip();

        return buffer;
    }

    private int readHeader(CheckSum reader) throws IOException {
        byte[] data = reader.read(HEADER_SIZE);

        String signature = new String(
                data,
                0,
                4,
                StandardCharsets.US_ASCII
        );

        int version = ByteBuffer.wrap(data,4,4)
                .order(ByteOrder.BIG_ENDIAN)
                .getInt();

        int entriesSize = ByteBuffer.wrap(data,8,4)
                .order(ByteOrder.BIG_ENDIAN)
                .getInt();

        if(!signature.equals(SIGNATURE)){
            throw new InvalidIndexException("lib.Index signature does not match with SIGNATURE");
        }

        if(version != VERSION_NUMBER){
            throw new InvalidIndexException("lib.Index version does not match with version number of bit");
        }

        return entriesSize;

    }
//   now the channel just read 12 bytes of header so the pointer is at entries data ,
//    first read 64 bytes if the last byte is not 0 then we have not reached the padding so read another 8 bytes until u find the padding
//    padding refers to the null bytes we added at the end of the entry to make its size multiple of 8 in lib.Index.Entry.toBytes() method
    private void readEntries(CheckSum reader, int noOfEntries) throws IOException {
        for(int i=0;i<noOfEntries;i++){
//            read entry
            byte[] entry = reader.read(ENTRY_MIN_SIZE);
            while (entry[entry.length -1] != 0){
                byte[] extra = reader.read(ENTRY_BLOCK);
                entry = concatenate(entry,extra);
            }
            Entry entryObject = Entry.parseEntry(entry);
            store_entry(entryObject);
        }
    }

    private void store_entry(Entry entryObject) {
        entries.put(entryObject.pathName(),entryObject);
    }

    private void discardConflicts(Entry entry) {
        String name = entry.pathName();
        entries.keySet().removeIf(existing ->
                existing.startsWith(name + "/") || name.startsWith(existing + "/")
        );
    }

    private byte[] concatenate(byte[] entry, byte[] extra) {
        byte[] data = new byte[entry.length + extra.length];
        int k =0 ;
        int i=0;
        while (k < entry.length){
            data[k] = entry[k];
            k++;
        }
        while (i< extra.length){
            data[k] = extra[i];
            k++;
            i++;
        }
        return data;
    }

    private void write(byte[] bytes) throws IOException {
        lockFile.write(bytes);
        digest.update(bytes);
    }

    private void beginWrite() throws NoSuchAlgorithmException {
        digest = MessageDigest.getInstance("SHA-1");
    }

    private void clear(){
        this.entries = new TreeMap<>();
        this.changed = false;
    }

    public Map<String, Entry> getEntries() {
        return entries;
    }

    public List<lib.database.Entry> blobEntries(){
        return entries.values()
                .stream()
                .map(entry -> {
                    return new lib.database.Entry(
                            entry.objectId,
                            entry.path,
                            entry.mode == Entry.EXECUTABLE_MODE
                    );
                }).toList();
    }
}
