package ua.cv.westward.smscallblocker.ui.log;

public class LogViewModel {

//    public static final String TAG = PersistentLog.class.getSimpleName();
//    private static final int CHUNK_SIZE = 1024;

    // 1. There is a system 1 megabyte limit for Android Binder transaction data. Unfortunately, limiting
    // the log size to 1 megabyte is not enough. The TransactionTooLargeException appears in logcat
    // far earlier, at 300-500k Bundle size. I found in the Android sources a constant LOG_TRANSACTIONS_OVER_SIZE
    // of 300 k. Because we don't have a way to ask the system "how much is enough", let's use that value.
    // 2. The value is divided by 2, because the log is written in UTF encoding (2 bytes per character).
    private static final int MAX_SHARED_LOG_SIZE = (300 * 1024) / 2;

//    private final Context context;
//    private final LogDao logDao;
//    private final PublishRelay<Boolean> eventsRelay = PublishRelay.create();

//    @Inject
//    public PersistentLog( Context context, LogDao logDao ) {
//        this.context = context;
//        this.logDao = logDao;
//    }

    /**
     * Removes a log history from storage. Caller must handle a possible error.
     */
//    @SuppressLint( "LogNotTimber" )
//    public Completable cleanup() {
//        return Completable.fromAction( logDao::cleanDatabase )
//            // Write an error directly to Android log because it happens in the Timber log cleanup flow.
//            .doOnError( ex -> Log.e( TAG, String.format( "Failed to cleanup the log db: %s", ex.getMessage() )))
//            .compose( RxUtils.applyCompletableSchedulers() );
//    }

    /**
     * Returns an observable which notifies on new log database updates.
     * Warning: Events are emitted on I/O thread (not main), because there is only one subscriber
     * which has it's own background thread logic. So it's redundant to pass events via main thread.
     */
//    public Observable<Boolean> getEvents() {
//        return eventsRelay;
//    }

    /**
     * Fetches recent logs as async collection. Caller must handle a possible error.
     */
//    @SuppressLint( "LogNotTimber" )
//    public Single<List<LogEntry>> getLog() {
//        return Single.fromCallable( logDao::getRecentLogEntries )
//            .doOnError( ex -> Log.e( TAG, String.format( "Failed to read the log: %s", ex.getMessage() )))
//            .compose( RxUtils.applySingleSchedulers() );
//    }

    /**
     * Fetches recent logs as String. Caller must handle a possible error.
     */
//    @SuppressLint( "LogNotTimber" )
//    public Single<String> getLogAsText() {
//        return Single.fromCallable( () -> {
//                // Assemble Log lines in a builder
//                final SimpleDateFormat df = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
//                final StringBuilder linesBuilder = new StringBuilder( 128 * 1024 );
//                for( LogEntry entry: logDao.getRecentLogEntries() ) {
//                    makeSharedLogLine( entry, df, linesBuilder );
//                }
//                // Assemble log header in a builder
//                final int logSize = linesBuilder.length();
//                final int totalSize = Math.min( logSize, MAX_SHARED_LOG_SIZE );
//                final StringBuilder logBuilder = new StringBuilder( totalSize + 512 );
//                makeExportLogHeader( logBuilder );
//                // Append log lines below the header
//                // Optionally cut off the beginning of log lines, if their size bigger than 1 megabyte
//                if( logSize > MAX_SHARED_LOG_SIZE ) {
//                    for( int i = logSize - MAX_SHARED_LOG_SIZE; i < logSize; i++ ) {
//                        if( linesBuilder.charAt( i ) == '\n' ) {
//                            logBuilder.append( linesBuilder, i + 1, logSize );
//                            break;
//                        }
//                    }
//                } else {
//                    logBuilder.append( linesBuilder );
//                }
//                return logBuilder.toString();
//            })
//            .doOnError( ex -> Log.e( TAG, String.format( "Failed to read the log: %s", ex.getMessage() )))
//            .compose( RxUtils.applySingleSchedulers() );
//    }

    /**
     * Exports the log into a file. Caller must handle a possible error.
     */
//    @SuppressWarnings( "java:S6300" )       // False sonar warning, Logfile cannot be encrypted
//    public Completable exportToFile( @NonNull Uri fileUri ) {
//        return Completable.fromAction( () -> {
//                try( ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor( fileUri, "w" )) {
//                    try( BufferedWriter writer = new BufferedWriter( new FileWriter( pfd.getFileDescriptor() ))) {
//                        final StringBuilder lineBuilder = new StringBuilder( 512 );
//                        final char[] chunk = new char[CHUNK_SIZE];
//                        final SimpleDateFormat formatter = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
//                        // Header
//                        makeExportLogHeader( lineBuilder );
//                        write( lineBuilder, chunk, writer );
//                        // Log lines
//                        try( Cursor cursor = logDao.getLogCursor() ) {
//                            if( cursor.moveToFirst() ) {
//                                do {
//                                    lineBuilder.setLength( 0 );
//                                    makeExportLogLine( cursor, formatter, lineBuilder );
//                                    write( lineBuilder, chunk, writer );
//                                } while( cursor.moveToNext() );
//                            }
//                        }
//                        // Finalize the task
//                        writer.flush();
//                        Timber.tag( TAG ).i( "Log is successfully exported" );
//                    }
//                }
//            })
//            .doOnError( ex -> Timber.tag( TAG ).e( "Failed to export a log file: %s", ex.getMessage() ))
//            .compose( RxUtils.applyCompletableSchedulers() );
//    }

    /**
     * Writes a new entry to the persistent log.
     */
//    @SuppressLint( "LogNotTimber" )
//    public void write( @NonNull LogEntry entry ) {
//        Completable.fromAction( () -> {
//                logDao.insert( entry );
//                eventsRelay.accept( true );
//            })
//            .onErrorComplete( ex -> {
//                // Write an error directly to Android log because it happens in the Timber log
//                // writing flow.
//                Log.e( TAG, String.format( "Failed to write an entry to the persistent log: %s", ex.getMessage() ));
//                return true;
//            })
//            .compose( RxUtils.applyCompletableSchedulers() )
//            .subscribe();
//    }

//    private static void makeExportLogHeader( @NonNull StringBuilder sb ) {
//        sb.append( String.format( "Device name: %s%n", Utils.getDeviceName() ));
//        sb.append( String.format( Locale.US, "Android version: %s, API level %d%n", Build.VERSION.RELEASE, Build.VERSION.SDK_INT ));
//        sb.append( String.format("SmartApp version: %s (%s)%n", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE ));
//        sb.append( "----------------\n" );
//    }

//    private static void makeExportLogLine( @NonNull Cursor cursor, @NonNull SimpleDateFormat formatter, @NonNull StringBuilder sb ) {
//        sb.append( String.format( "%s [%-5s] [%-20.20s] - %s%n",
//            formatter.format( new Date( cursor.getLong( LogDaoSchema.CURSOR_TIMESTAMP ))),
//            cursor.getString( LogDaoSchema.CURSOR_LEVEL ),
//            cursor.getString( LogDaoSchema.CURSOR_TAG ),
//            cursor.getString( LogDaoSchema.CURSOR_MESSAGE )));
//    }

//    private static void makeSharedLogLine( @NonNull LogEntry entry, @NonNull SimpleDateFormat formatter, @NonNull StringBuilder sb ) {
//        sb.append( String.format( "%s [%-5s] [%-20.20s] - %s%n",
//            formatter.format( new Date( entry.getTimestamp() )),
//            entry.getLevel().name(),
//            entry.getTag(),
//            entry.getMessage() ));
//    }

//    private static void write( StringBuilder sb, char[] chunk, BufferedWriter writer ) throws IOException {
//        final int len = sb.length();
//        for( int start = 0; start < len; start += CHUNK_SIZE ) {
//            final int end = Math.min( start + CHUNK_SIZE, len );
//            sb.getChars( start, end, chunk, 0 );        // Create no new buffer
//            writer.write( chunk, 0, end - start );      // This is faster than just copying one byte at the time
//        }
//    }

}
