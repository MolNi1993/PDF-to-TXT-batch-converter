package app.pdftotxt;

import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Reads the embedded text of a PDF page by page, reporting progress and stopping on cancel. */
final class PdfText {
    private PdfText() { }

    /** PDF data kept in memory while parsing; larger amounts go to temporary files. */
    static final long MAX_MAIN_MEMORY = 48L * 1024 * 1024;

    interface Listener {
        /** Called once the page count is known (done = 0) and after every page. */
        void onPage(int done, int pageCount);
    }

    /** Thrown when the user cancels; ends the current file immediately. */
    static final class CancelledException extends IOException {
        CancelledException() {
            super("cancelled");
        }
    }

    static String extract(File pdf, File tempDir, AtomicBoolean cancel, Listener listener) throws IOException {
        MemoryUsageSetting memory = MemoryUsageSetting.setupMixed(MAX_MAIN_MEMORY).setTempDir(tempDir);
        long loadStart = System.currentTimeMillis();
        try (PDDocument document = PDDocument.load(pdf, memory)) {
            int pages = document.getNumberOfPages();
            DebugLog.i("PDF", "  loaded in " + (System.currentTimeMillis() - loadStart) + " ms, pages: " + pages
                    + ", encrypted: " + document.isEncrypted() + ", PDF version: " + document.getVersion());
            listener.onPage(0, pages);
            Stripper stripper = new Stripper(cancel, listener, pages);
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private static final class Stripper extends PDFTextStripper {
        private final AtomicBoolean cancel;
        private final Listener listener;
        private final int pageCount;
        private long pageStart;

        Stripper(AtomicBoolean cancel, Listener listener, int pageCount) throws IOException {
            super();
            this.cancel = cancel;
            this.listener = listener;
            this.pageCount = pageCount;
        }

        @Override
        protected void startPage(PDPage page) throws IOException {
            if (cancel.get()) throw new CancelledException();
            pageStart = System.currentTimeMillis();
            super.startPage(page);
        }

        @Override
        protected void endPage(PDPage page) throws IOException {
            super.endPage(page);
            int done = getCurrentPageNo();
            DebugLog.i("PDF", "  page " + done + "/" + pageCount + " in " + (System.currentTimeMillis() - pageStart) + " ms");
            listener.onPage(done, pageCount);
        }
    }
}
