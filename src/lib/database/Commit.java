package lib.database;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Commit implements BitObject {

    private String ObjectId;
    private String treeOId;
    private String parent;
    private Author author;
    private String message;

    public Commit(String treeOId,String parent,Author author, String message) {
        this.parent = parent;
        this.treeOId = treeOId;
        this.author = author;
        this.message = message;
    }

    @Override
    public String getType() {
        return "commit";
    }

    @Override
    public String getObjectId() {
        return this.ObjectId;
    }

    @Override
    public void setObjectId(String id) {
        this.ObjectId = id;
    }

    @Override
    public byte[] serialize() {

        List<String> lines = new ArrayList<>();
        lines.add("tree " + treeOId);
        if(parent != null){
            lines.add("parent "+parent);
        }
        lines.add("author " + author);
        lines.add("committer "+ author);
        lines.add("");
        lines.add(message);
        return String.join(
                "\n",
                lines
        ).getBytes(StandardCharsets.UTF_8);
    }
}
