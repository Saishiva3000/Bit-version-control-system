package lib.database;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

public non-sealed class Tree implements BitObject, TreeNode {

    private String name;
    private String objectId;
    private final Map<String,TreeNode> entries = new TreeMap<>();

    public Tree(String name) {
        this.name = name;
    }

    @Override
    public String getType() {
        return "tree";
    }

    @Override
    public String getObjectId() {
        return this.objectId;
    }

    @Override
    public void setObjectId(String id) {
        this.objectId = objectId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public byte[] serialize() {

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        for (TreeNode node : entries.values()){
            if(node instanceof Tree child){
                stream.writeBytes(child.serializeTree());
            }
            else{
                stream.writeBytes(serializeEntry((Entry) node));
            }
        }
        return stream.toByteArray();
    }

    private byte[] serializeEntry(Entry entry){
        String headerString = entry.getFileMode() + " " +"blob"+ " "+ entry.getName().getFileName().toString() + "\0";
        byte[] headers = headerString.getBytes();
        byte[] data = entry.getObjectId().getBytes();

        ByteArrayOutputStream stream = new ByteArrayOutputStream();

        stream.writeBytes(headers);
        stream.writeBytes(data);

        return stream.toByteArray();
    }

    private byte[] serializeTree(){
        String headerString = "040000"+" "+"tree" + " " + this.getName() + "/0";
        byte[] headers = headerString.getBytes();
        byte[] data = this.getObjectId().getBytes();

        ByteArrayOutputStream stream = new ByteArrayOutputStream();

        stream.writeBytes(headers);
        stream.writeBytes(data);

        return stream.toByteArray();
    }

    public static Tree build(List<Entry> entries){
        List<Entry> sortedEntries = entries.stream()
                .sorted(Comparator.comparing(Entry::getName))
                .toList();

        Tree tree = new Tree(null);
        for(Entry entry : sortedEntries){
            tree.addEntry(
                    entry.parentDirectories(),
                    entry
            );
        }
        return tree;
    }

    public void addEntry(List<Path> parents, Entry entry){
        Tree current = this;

        for(Path path : parents){
            String dirName = path.getFileName().toString();
            TreeNode node = current.entries.get(dirName);
            if(node == null){
                Tree tree = new Tree(dirName);
                current.entries.put(dirName,tree);
                current = tree;
            }
            else {
                current = (Tree)node;
            }
        }

        String filename = entry.getName()
                .getFileName()
                .toString();

        current.entries.put(filename,entry);
    }

    public void traverse(Consumer<Tree> consumer){

        for (TreeNode node : entries.values()){
            if(node instanceof  Tree child){
                child.traverse(consumer);
            }
        }
        consumer.accept(this);
    }
}
