package app.adshield.home;

import org.junit.Test;
import static org.junit.Assert.*;

public class VersioningTest {
    @Test public void comparesDottedVersionsNumerically() {
        assertTrue(Versioning.compare("1.10", "1.9") > 0);
        assertEquals(0, Versioning.compare("v1.2.0", "1.2"));
        assertTrue(Versioning.compare("0.9.9", "1.0") < 0);
    }
    @Test public void parsesAndNormalizesReleaseTag() {
        assertEquals("1.4.2", Versioning.parseTag("{\"tag_name\":\"v1.4.2\"}"));
        assertEquals("", Versioning.parseTag("{}"));
        assertEquals("2.0", Versioning.normalizeTag(" V2.0 "));
    }
    @Test public void parsesReleaseUrl() {
        assertEquals("https://github.com/a/b/releases/tag/v1", Versioning.parseHtmlUrl("{\"html_url\":\"https://github.com/a/b/releases/tag/v1\"}"));
    }
}
