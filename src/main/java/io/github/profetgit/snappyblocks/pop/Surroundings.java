package io.github.profetgit.snappyblocks.pop;

import io.github.profetgit.snappyblocks.SnappyBlocks;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.LinkedHashSet;
import java.util.Set;

// A connected-texture model picks its picture from the blocks round it. A copy that shakes or turns tells the renderer
// that its solid neighbours are air, so the sides turned out from under them are lit; handed on to the model, that
// unconnects the block (GitHub #74). The model is called through this stand-in, which gives it the real surroundings.
public final class Surroundings {
    private static boolean warned;

    private Surroundings() {}

    // model, with every argument that is hidden swapped for real
    public static <T> T real(Class<T> type, T model, Object hidden, Object real) {
        Set<Class<?>> types = new LinkedHashSet<>();
        types.add(type);
        for (Class<?> c = model.getClass(); c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) if (Modifier.isPublic(i.getModifiers())) types.add(i);
        }
        try {
            return type.cast(Proxy.newProxyInstance(model.getClass().getClassLoader(), types.toArray(new Class<?>[0]), (proxy, method, args) -> {
                if (args != null) for (int i = 0; i < args.length; i++) if (args[i] == hidden) args[i] = real;
                try {
                    return method.invoke(model, args);
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
            }));
        } catch (IllegalArgumentException e) {
            if (!warned) {
                warned = true;
                SnappyBlocks.LOG.warn("Snappy Blocks: a block model can't be wrapped, its copy may show unconnected ({})", e.toString());
            }
            return model;
        }
    }
}
