package mods.betterfoliage.event;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Minimal replacement for the Forge mod event bus: dispatches posted events to the methods annotated with
 * {@link SubscribeEvent} on registered objects, in priority order, then in registration order.
 */
public final class EventBus {

    private static final class Listener {
        final Object target;
        final Method method;
        final Class<?> eventType;
        final EventPriority priority;

        Listener(Object target, Method method, EventPriority priority) {
            this.target = target;
            this.method = method;
            this.eventType = method.getParameterTypes()[0];
            this.priority = priority;
        }
    }

    private volatile List<Listener> listeners = new ArrayList<>();

    public synchronized void register(Object target) {
        List<Listener> updated = new ArrayList<>(listeners);
        for (Method method : target.getClass().getMethods()) {
            SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
            if (annotation == null || method.getParameterCount() != 1) continue;
            method.setAccessible(true);
            updated.add(new Listener(target, method, annotation.priority()));
        }
        updated.sort(Comparator.comparing(listener -> listener.priority));
        listeners = updated;
    }

    public void post(Object event) {
        for (Listener listener : listeners) {
            if (!listener.eventType.isInstance(event)) continue;
            try {
                listener.method.invoke(listener.target, event);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException) throw (RuntimeException) cause;
                if (cause instanceof Error) throw (Error) cause;
                throw new RuntimeException(cause);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
