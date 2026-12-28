package com.veryplace.bookmarks.internal.website;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PageDetailsTests {

    @Test
    void readsTheTitleAndTheDescription() throws IOException {
        assertThat(read("""
                <!doctype html><html><head>
                <title>  Trains &amp;
                    buses </title>
                <meta name="Description" content="Every train in &quot;Goa&quot;">
                </head><body><svg><title>An icon</title></svg></body></html>
                """)).isEqualTo(new PageDetails("Trains & buses", "Every train in \"Goa\""));
    }

    /** They leave out the name of the website. */
    @Test
    void prefersTheTextsForLinks() throws IOException {
        assertThat(read("""
                <title>Trains | Example News | Home</title>
                <meta property="og:title" content="Trains">
                <meta name="description" content="Long">
                <meta property="og:description" content="Short">
                """)).isEqualTo(new PageDetails("Trains", "Short"));
    }

    @Test
    void takesTheOtherTextWhenOneIsEmpty() throws IOException {
        assertThat(read("<title>Trains</title><meta property='og:title' content=' '>"))
                .isEqualTo(new PageDetails("Trains", null));
    }

    @Test
    void hasNothingWithoutATitle() throws IOException {
        assertThat(read("<title> </title><h1>Hello</h1>")).isEqualTo(PageDetails.NONE);
        assertThat(read("")).isEqualTo(PageDetails.NONE);
    }

    @Test
    void cutsTextsThatAreTooLong() throws IOException {
        PageDetails details = read(
                "<title>" + "🌴".repeat(300) + "</title><meta name=description content='" + "a".repeat(9000) + "'>");

        assertThat(details.title()).isEqualTo("🌴".repeat(199) + "…");
        assertThat(details.description()).isEqualTo("a".repeat(499) + "…");
    }

    @Test
    void neverReadsCodeAsATitle() throws IOException {
        assertThat(read("<script>document.write('<title>Wrong</title>')</script><title>Right<b>!</title>")
                        .title())
                .isEqualTo("Right<b>!");
    }

    @Test
    void understandsOldKindsOfText() throws IOException {
        Charset japanese = Charset.forName("Shift_JIS");
        byte[] saysItInThePage = "<meta charset=shift_jis><title>東京</title>".getBytes(japanese);
        byte[] saysNothing = "<title>東京</title>".getBytes(japanese);

        assertThat(PageDetails.read(saysItInThePage, null).title()).isEqualTo("東京");
        assertThat(PageDetails.read(saysNothing, japanese).title()).isEqualTo("東京");
    }

    private static PageDetails read(String page) throws IOException {
        return PageDetails.read(page.getBytes(StandardCharsets.UTF_8), null);
    }
}
