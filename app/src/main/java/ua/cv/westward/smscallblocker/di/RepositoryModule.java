package ua.cv.westward.smscallblocker.di;

import javax.inject.Singleton;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepositoryImpl;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepository;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepositoryImpl;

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
