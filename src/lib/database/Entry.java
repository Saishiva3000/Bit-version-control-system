package lib.database;

import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public non-sealed class Entry implements TreeNode {

    private final String REGULAR_MODE = "100644";
    private final String EXECUTABLE_MODE = "100755";

    private String objectId;
    private Path name;
    private Set<PosixFilePermission> permissions;

    public Entry(String objectId, Path name,Set<PosixFilePermission> permissions) {
        this.objectId = objectId;
        this.name = name;
        this.permissions = permissions;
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
        boolean executable = permissions.contains(
                PosixFilePermission.OWNER_EXECUTE
        );

        return executable
                ? this.EXECUTABLE_MODE : this.REGULAR_MODE;
    }

    public List<Path> parentDirectories(){
        List<Path> parents = new ArrayList<>();
        Path parent = this.name.getParent();
        while (parent != null){
            parents.add(parent);
            parent = parent.getParent();
        }
        return parents;
    }
}
