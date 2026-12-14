/*
 * Copyright 2004-2005 Alexey Efimov
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package consulo.images.impl.editor;

import org.jspecify.annotations.Nullable;
import consulo.util.concurrent.coroutine.Coroutine;
import consulo.fileEditor.FileEditorRequest;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.disposer.Disposer;
import consulo.fileEditor.FileEditor;
import consulo.fileEditor.FileEditorPolicy;
import consulo.fileEditor.FileEditorProvider;
import consulo.images.editor.ImageFileEditorImpl;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import org.intellij.images.fileTypes.ImageFileTypeManager;

import jakarta.annotation.Nonnull;

/**
 * Image editor provider.
 *
 * @author <a href="mailto:aefimov.box@gmail.com">Alexey Efimov</a>
 */
@ExtensionImpl
final class ImageFileEditorProvider implements FileEditorProvider<FileEditorRequest<VirtualFile>>, DumbAware {
    private final ImageFileTypeManager typeManager;

    @Inject
    ImageFileEditorProvider(ImageFileTypeManager typeManager) {
        this.typeManager = typeManager;
    }

    @Override
    public Coroutine<FileEditorRequest<VirtualFile>, @Nullable FileEditorRequest<VirtualFile>> acceptAsync() {
        return FileEditorProvider.acceptIf(request -> typeManager.getBinaryImageFileType() == request.file().getFileType() ? request : null);
    }

    @RequiredUIAccess
    @Override
    @Nonnull
    public FileEditor create(@Nonnull FileEditorRequest<VirtualFile> request) {
        return new ImageFileEditorImpl(request.project(), request.file());
    }

    @Override
    public void disposeEditor(@Nonnull FileEditor editor) {
        Disposer.dispose(editor);
    }

    @Override
    @Nonnull
    public String getEditorTypeId() {
        return "images";
    }

    @Override
    @Nonnull
    public FileEditorPolicy getPolicy() {
        return FileEditorPolicy.HIDE_DEFAULT_EDITOR;
    }
}
