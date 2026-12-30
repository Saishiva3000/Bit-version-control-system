package lib;

import lib.database.BitObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.Deflater;

public class DataSource {

    private Path objectDirectory;

    public DataSource(Path projectDirectory){
        this.objectDirectory= projectDirectory;
    }

    public void store(BitObject object) throws NoSuchAlgorithmException, IOException {
        byte[] data = object.serialize();
        if(data != null){
            String headerString = object.getType()+ " " +data.length + "\0";
            byte[] headers = headerString.getBytes(StandardCharsets.UTF_8);
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            stream.writeBytes(headers);
            stream.writeBytes(data);
            byte[] objectData = stream.toByteArray();
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] objectIdBytes = digest.digest(objectData);
            String objectId = HexFormat.of().formatHex(objectIdBytes);
            Path objectPathDir = objectDirectory
                    .resolve(objectId.substring(0,2))
                    .resolve(objectId.substring(2));
            if(!Files.exists(objectPathDir)){
                Path objectPath = Files.createDirectories(objectPathDir.getParent());
            }
            Deflater deflater =  new Deflater(Deflater.BEST_SPEED);
            deflater.setInput(objectData);
            byte[] buffer = new byte[1024];
            deflater.finish();
            ByteArrayOutputStream stream1 = new ByteArrayOutputStream();
            while(!deflater.finished()) {
                int count = deflater.deflate(buffer);
                stream1.write(buffer, 0,count);
            }
            byte[] compressedData = stream1.toByteArray();
            TempFileIdGen gen = new TempFileIdGen();
            Path tempPath = Files.createTempFile(objectPathDir.getParent(),gen.generate(),"");
            Files.write(tempPath,compressedData);
            Files.move(tempPath,objectPathDir, StandardCopyOption.ATOMIC_MOVE);
            deflater.end();
            object.setObjectId(objectId);
        }
    }
}
