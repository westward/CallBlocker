package ua.cv.westward.blocker.model.data;

/**
 * Created by Vladimir Kuts on 26.04.2026.
 */
@FunctionalInterface
public interface ThrowingFunction<T, R> {
    R apply(T t) throws Exception;
}
