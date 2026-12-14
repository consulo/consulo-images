package consulo.images.svg.impl.editor;

import org.jspecify.annotations.Nullable;
import consulo.application.concurrent.coroutine.ReadLock;
import consulo.util.concurrent.coroutine.Coroutine;
import consulo.fileEditor.text.TextEditorRequest;
import consulo.fileEditor.FileEditorRequest;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.concurrent.ApplicationConcurrency;
import consulo.application.dumb.DumbAware;
import consulo.document.event.DocumentEvent;
import consulo.document.event.DocumentListener;
import consulo.fileEditor.*;
import consulo.fileEditor.text.TextEditorProvider;
import consulo.images.editor.ImageFileEditorImpl;
import consulo.images.svg.SVGFileType;
import consulo.images.svg.internal.SVGFileProcessor;
import consulo.language.file.light.LightVirtualFile;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import org.intellij.images.editor.ImageFileEditor;

import jakarta.annotation.Nonnull;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * @author VISTALL
 * @since 2018-08-08
 */
@ExtensionImpl
public class SVGFileEditorProvider implements FileEditorProvider<TextEditorRequest>, DumbAware {
    private final TextEditorWithPreviewFactory myTextEditorWithPreviewFactory;
    private final ApplicationConcurrency myApplicationConcurrency;

    @Inject
    public SVGFileEditorProvider(TextEditorWithPreviewFactory textEditorWithPreviewFactory, ApplicationConcurrency applicationConcurrency) {
        myTextEditorWithPreviewFactory = textEditorWithPreviewFactory;
        myApplicationConcurrency = applicationConcurrency;
    }

    @Override
    @SuppressWarnings("NullAway")
    public Coroutine<FileEditorRequest<VirtualFile>, @Nullable TextEditorRequest> acceptAsync() {
        // the cheap check goes first and needs no lock, the document of the text half is loaded under read lock
        return FileEditorProvider.<FileEditorRequest<VirtualFile>>acceptIf(request -> accept(request) ? request : null)
            .then(ReadLock.apply(TextEditorProvider::loadDocument));
    }

    private static boolean accept(FileEditorRequest<VirtualFile> request) {
        return request.file().getFileType() == SVGFileType.INSTANCE && request.project().getApplication()
            .getExtensionPoint(SVGFileProcessor.class)
            .hasAnyExtensions();
    }

    @RequiredUIAccess
    @Nonnull
    @Override
    public FileEditor create(@Nonnull TextEditorRequest request) {
        Project project = request.project();
        VirtualFile file = request.file();
        ImageFileEditor viewer = new ImageFileEditorImpl(project, file);

        TextEditor editor = (TextEditor)TextEditorProvider.getInstance().create(request);
        editor.getEditor().getDocument().addDocumentListener(
            new DocumentListener() {
                private Future<?> myFuture = CompletableFuture.completedFuture(null);

                @Override
                public void documentChanged(DocumentEvent event) {
                    myFuture.cancel(false);
                    myFuture = myApplicationConcurrency.getScheduledExecutorService().schedule(
                        () -> viewer.getImageEditor()
                            .setValue(new LightVirtualFile("preview.svg", file.getFileType(), event.getDocument().getText())),
                        500,
                        TimeUnit.MILLISECONDS
                    );
                }
            },
            editor
        );
        return myTextEditorWithPreviewFactory.create(editor, viewer, "SvgEditor");
    }

    @Nonnull
    @Override
    public String getEditorTypeId() {
        return "svg.images";
    }

    @Nonnull
    @Override
    public FileEditorPolicy getPolicy() {
        return FileEditorPolicy.HIDE_DEFAULT_EDITOR;
    }
}
