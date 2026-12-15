package me.maartin0.CarpetSurvivalBots;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.arguments.coordinates.Coordinates;

import java.lang.reflect.Method;

/**
 * Command argument factories that work on both 26.3 and 26.4.
 * 26.4 replaced Brigadier's argument types with vanilla wrappers and changed the
 * return types of {@code vec3()} and {@code rotation()}, so one jar can't link
 * against either version's methods directly. Remove this when dropping 26.3.
 */
final class Args {
    private static final Method INTEGER_26_4 = find("net.minecraft.commands.arguments.IntegerArgument", "integer", int.class, int.class);
    private static final Method VEC3 = find("net.minecraft.commands.arguments.coordinates.Vec3Argument", "vec3");
    private static final Method ROTATION = find("net.minecraft.commands.arguments.coordinates.RotationArgument", "rotation");

    static ArgumentType<Integer> integer(int min, int max) {
        return INTEGER_26_4 != null ? invoke(INTEGER_26_4, min, max) : IntegerArgumentType.integer(min, max);
    }

    static int getInteger(CommandContext<?> context, String name) {
        return context.getArgument(name, Integer.class);
    }

    static ArgumentType<Coordinates> vec3() {
        return invoke(VEC3);
    }

    static ArgumentType<Coordinates> rotation() {
        return invoke(ROTATION);
    }

    private static Method find(String className, String name, Class<?>... params) {
        try {
            return Class.forName(className).getMethod(name, params);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T invoke(Method method, Object... args) {
        try {
            return (T) method.invoke(null, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported Minecraft version", e);
        }
    }
}
