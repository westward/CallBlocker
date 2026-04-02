package ua.cv.westward.smscallblocker.utils;

import io.reactivex.CompletableTransformer;
import io.reactivex.MaybeTransformer;
import io.reactivex.ObservableTransformer;
import io.reactivex.SingleTransformer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;

/**
 * Take a look on the <a href="https://blog.danlew.net/2015/03/02/dont-break-the-chain/">Don't break a chain</a>
 * before complaining on raw types in this class.
 * <p>>
 * Hint: transform is allocated only once.
 */
public class RxUtils {

    private RxUtils() {
        // no-op
    }

    @SuppressWarnings( {"unchecked", "java:S1905"} )
    public static <T> ObservableTransformer<T, T> applySchedulers() {
        return (ObservableTransformer<T, T>) observableSchedulersTransformer;
    }

    public static CompletableTransformer applyCompletableSchedulers() {
        return completableSchedulersTransformer;
    }

    @SuppressWarnings( {"unchecked", "java:S1905"} )
    public static <T> SingleTransformer<T, T> applySingleSchedulers() {
        return (SingleTransformer<T, T>) singleSchedulersTransformer;
    }

    @SuppressWarnings("unchecked")
    public static <T> MaybeTransformer<T, T> applyMaybeSchedulers() {
        return (MaybeTransformer<T, T>) maybeSchedulersTransformer;
    }

    /**/

    @SuppressWarnings( "rawtypes" )
    private static final ObservableTransformer observableSchedulersTransformer =
        observable -> observable.subscribeOn( Schedulers.io() )
            .observeOn( AndroidSchedulers.mainThread() );

    private static final CompletableTransformer completableSchedulersTransformer =
        observable -> observable.subscribeOn( Schedulers.io() )
            .observeOn( AndroidSchedulers.mainThread() );

    @SuppressWarnings( "rawtypes" )
    private static final SingleTransformer singleSchedulersTransformer =
        observable -> observable.subscribeOn( Schedulers.io() )
            .observeOn( AndroidSchedulers.mainThread() );

    @SuppressWarnings( "rawtypes" )
    private static final MaybeTransformer maybeSchedulersTransformer =
        observable -> observable.subscribeOn( Schedulers.io() )
            .observeOn( AndroidSchedulers.mainThread() );
}
