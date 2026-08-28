package lib.database;

public interface BitObject {

    public String getType();

    public String getObjectId();

    public void setObjectId(String id);

    public String toString();

    byte[] serialize();
}
