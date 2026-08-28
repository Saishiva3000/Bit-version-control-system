package lib.database;

import java.nio.charset.StandardCharsets;

public class Blob implements BitObject {

    private byte[] bytes;
    private String objectId;

    public Blob(byte[] bytes){
        this.bytes = bytes;
    }

    public String getType(){
        return "blob";
    }

    public byte[] serialize() {
        return bytes;
    }

    public String getObjectId(){
        return this.objectId;
    }

    public void setObjectId(String id){
        this.objectId = id;
    }

    @Override
    public String toString(){
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
