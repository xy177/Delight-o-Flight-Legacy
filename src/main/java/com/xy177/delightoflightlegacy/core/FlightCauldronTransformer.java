package com.xy177.delightoflightlegacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class FlightCauldronTransformer implements IClassTransformer {
    private static final String CAULDRON = "net.minecraft.block.BlockCauldron";
    private static final String TICK = "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;"
        + "Lnet/minecraft/block/state/IBlockState;Ljava/util/Random;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !CAULDRON.equals(transformedName)) {
            return bytes;
        }
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(writer, 0);
        String method = CAULDRON.equals(name) ? "randomTick" : "func_180645_a";
        MethodVisitor tick = writer.visitMethod(Opcodes.ACC_PUBLIC, method, TICK, null, null);
        tick.visitCode();
        for (int i = 0; i <= 4; i++) {
            tick.visitVarInsn(Opcodes.ALOAD, i);
        }
        tick.visitMethodInsn(Opcodes.INVOKESPECIAL, reader.getSuperName(), method, TICK, false);
        for (int i = 1; i <= 4; i++) {
            tick.visitVarInsn(Opcodes.ALOAD, i);
        }
        tick.visitMethodInsn(Opcodes.INVOKESTATIC, "com/xy177/delightoflightlegacy/FlightClimate", "cauldron", TICK, false);
        tick.visitInsn(Opcodes.RETURN);
        tick.visitMaxs(0, 0);
        tick.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
}
