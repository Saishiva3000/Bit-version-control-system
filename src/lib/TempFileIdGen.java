package lib;

import java.util.Random;

public class TempFileIdGen {

    private static final String randomAlpha = "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
            "abcdefghijklmnopqrstuvwxyz" +
            "0123456789";

    public String generate(){
        StringBuilder builder = new StringBuilder("tmp_obj_");

        Random random = new Random();
        for(int i=0;i<6;i++){
            builder.append(
                    randomAlpha.charAt(
                            random.nextInt(randomAlpha.length())
                    )
            );
        }
        return builder.toString();
    }
}
