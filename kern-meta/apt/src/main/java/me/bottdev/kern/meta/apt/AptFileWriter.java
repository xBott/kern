package me.bottdev.kern.meta.apt;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.bottdev.kern.meta.core.FileWriter;
import me.bottdev.kern.meta.core.exceptions.MetaFileOpenException;
import me.bottdev.kern.meta.core.exceptions.MetaFileWriteException;

import javax.tools.FileObject;
import java.io.IOException;
import java.io.Writer;

@RequiredArgsConstructor
public class AptFileWriter implements FileWriter {

    /// Creates the file when the writer is opened.
    @FunctionalInterface
    public interface FileCreator {
        FileObject create() throws IOException;
    }

    private final String name;
    private final FileCreator creator;

    @Getter
    private boolean isOpened;
    private Writer writer;

    @Override
    public void open() throws MetaFileOpenException {
        if (isOpened)
            throw new MetaFileOpenException("File Writer is already opened: " + name);

        try {
            writer = creator.create().openWriter();
            isOpened = true;

        } catch (IOException ex) {
            throw new MetaFileOpenException("Failed to open file: " + name, ex);

        }

    }

    @Override
    public void write(String value) throws MetaFileWriteException {
        if (!isOpened)
            throw new MetaFileWriteException("File Writer is not opened: " + name);

        try {
            writer.write(value);

        } catch (IOException ex) {
            throw new MetaFileWriteException("Failed to write value: " + name, ex);

        }

    }

    /// Closes the file. Does nothing if the writer is not opened.
    @Override
    public void close() throws IOException {
        if (!isOpened) return;
        isOpened = false;
        writer.close();
    }
}
