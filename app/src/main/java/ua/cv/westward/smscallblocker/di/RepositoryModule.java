package ua.cv.westward.smscallblocker.di;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Singleton;

import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepositoryImpl;

/**
 * Hilt module that binds the repository interface to its implementation
 * and provides a background ExecutorService.
 */
@Module
@InstallIn(SingletonComponent.class)
public abstract class RepositoryModule {

    @Binds
    @Singleton
    public abstract BlockerRepository bindBlockerRepository(BlockerRepositoryImpl impl);

    @Provides
    @Singleton
    public static ExecutorService provideExecutorService() {
        return Executors.newFixedThreadPool(4);
    }
}
