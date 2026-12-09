package organizer;

import com.google.gson.Gson;
import com.opencsv.CSVParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks that JUnit, Gson and OpenCSV are wired up. Delete once real tests exist. */
class SetupTest {
    @Test
    void gsonWorks() {
        assertEquals("[1,2]", new Gson().toJson(new int[]{1, 2}));
    }

    @Test
    void openCsvWorks() throws Exception {
        assertArrayEquals(new String[]{"song", "Hello, World"},
                new CSVParser().parseLine("song,\"Hello, World\""));
    }
}
