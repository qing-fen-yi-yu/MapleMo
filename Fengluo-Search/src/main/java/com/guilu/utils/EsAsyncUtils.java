package com.guilu.utils;

import org.elasticsearch.action.ActionListener;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class EsAsyncUtils {

    /**
     * 将 ES 的异步调用封装为 CompletableFuture
     */
    public static <T> CompletableFuture<T> toFuture(Consumer<ActionListener<T>> asyncCall) {
        CompletableFuture<T> future = new CompletableFuture<>();
        try {
            asyncCall.accept(ActionListener.wrap(
                    future::complete,
                    future::completeExceptionally
            ));
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
        return future;
    }

}
