package ua.cv.westward.smscallblocker.di;

import javax.inject.Singleton;

import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepository;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepositoryImpl;

@Module
@InstallIn(SingletonComponent.class)
public abstract class LogRepositoryModule {

    @Binds
    @Singleton
    public abstract LogRepository bindLogRepository( LogRepositoryImpl impl );
}
