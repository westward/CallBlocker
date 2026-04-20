package ua.cv.westward.blocker.di;

import dagger.hilt.EntryPoint;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.blocker.ui.base.ContextHelper;

/**
 * Hilt entry point that gives non-injected classes (e.g. BaseViewModel)
 * access to singleton-scoped dependencies without requiring constructor injection.
 */
@EntryPoint
@InstallIn(SingletonComponent.class)
public interface BaseViewModelEntryPoint {
    ContextHelper contextHelper();
}

