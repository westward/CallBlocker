package ua.cv.westward.blocker.di;

import javax.inject.Singleton;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.blocker.persistence.repository.BlockerRepository;
import ua.cv.westward.blocker.persistence.repository.BlockerRepositoryImpl;
import ua.cv.westward.blocker.persistence.repository.LogRepository;
import ua.cv.westward.blocker.persistence.repository.LogRepositoryImpl;

/**
 * Hilt module that binds the repository interface to its implementation
 */
@Module
@InstallIn(SingletonComponent.class)
public abstract class RepositoryModule {

    @Binds
    @Singleton
    public abstract BlockerRepository bindBlockerRepository( BlockerRepositoryImpl impl );


    @Binds
    @Singleton
    public abstract LogRepository bindLogRepository( LogRepositoryImpl impl );
}
