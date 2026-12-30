package lib.database;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public non-sealed class Entry implements TreeNode {

    private final String REGULAR_MODE = "100644";
    private final String EXECUTABLE_MODE = "100755";

    private String objectId;
    private Path name;
    private boolean executable;

    public Entry(String objectId, Path name, boolean executable) {
        this.objectId = objectId;
        this.name = name;
        this.executable = executable;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public Path getName() {
        return name;
    }

    public void setName(Path name) {
        this.name = name;
    }


    public String getFileMode() {
        return executable
                ? this.EXECUTABLE_MODE : this.REGULAR_MODE;
    }

    public List<Path> parentDirectories(){
        List<Path> parents = new ArrayList<>();
        Path parent = this.name.getParent();
        while (parent != null){
            parents.add(0,parent);
            parent = parent.getParent();
        }
        return parents;
    }
}
