import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A temporary diagnostic for CI: DefaultMinter's earlier way of building its NOIDs, which produced too few of them on
 * Oracle GraalVM 25.0.4 on Apple Silicon (65,569 and 33,756 instead of 1,500,625). It prints the number it builds, so
 * runs with and without the Graal JIT can be compared. Remove this, and its step in build.yml, once that's settled.
 */
public class NoidInit {

    static final char[] CHARS = { 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'm', 'n', 'o', 'p', 'q', 'r',
        's', 't', 'u', 'v', 'w', 'x', 'y', 'z', '1', '2', '3', '4', '5', '6', '7', '8', '9', '0' };

    static final int MAX_NOID_COUNT = 1_500_625;

    static final int NOID_LENGTH = 4;

    static final List<String> NOIDS;

    // The same loop that DefaultMinter used, in a static initializer as it was there
    static {
        final List<String> noids = new ArrayList<>(MAX_NOID_COUNT);
        int total = 1;

        for (int position = 0; position < NOID_LENGTH; position++) {
            total *= CHARS.length;
        }

        for (int index = 0; index < total; index++) {
            final char[] noid = new char[NOID_LENGTH];
            int remainder = index;

            for (int position = NOID_LENGTH - 1; position >= 0; position--) {
                noid[position] = CHARS[remainder % CHARS.length];
                remainder /= CHARS.length;
            }

            noids.add(new String(noid));
        }

        Collections.shuffle(noids);
        NOIDS = Collections.unmodifiableList(noids);
    }

    public static void main(final String[] aArgs) {
        System.out.println(NOIDS.size());
    }
}
