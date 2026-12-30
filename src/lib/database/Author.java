package lib.database;

import java.time.Instant;
import java.time.ZoneOffset;

public class Author {

    private String name;
    private String email;
    private Instant time;

    public Author(String name, String email, Instant time) {
        this.name = name;
        this.email = email;
        this.time = time;
    }

    @Override
    public String toString() {
        long timestamp = time.getEpochSecond();

        ZoneOffset offset = ZoneOffset.systemDefault()
                .getRules()
                .getOffset(time);

        int totalSeconds = offset.getTotalSeconds();
        int hours = Math.abs(totalSeconds)/3600;
        int min = Math.abs(totalSeconds % 3600)/60;

        String timezone = String.format(
                "%s%02d%02d",
                totalSeconds < 0 ? "-" : "+",
                hours,
                min
        );

        return name + " <"
                + email +
                "> "
                +timestamp
                +" "+
                timezone;
    }
}
