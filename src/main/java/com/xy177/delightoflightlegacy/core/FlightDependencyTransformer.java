package com.xy177.delightoflightlegacy.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class FlightDependencyTransformer implements IClassTransformer {
    private static final String DEPENDENCY = "xy177.farmersfuturedelight.common.";
    private static final String TRADES = DEPENDENCY + "registry.FFDModernVillagerTrades";
    private static final String PRICES = DEPENDENCY + "registry.FFDVillagerReputation";
    private static final String PIGLIN = DEPENDENCY + "entity.EntityPiglin";
    private static final String VILLAGERS = "com/xy177/delightoflightlegacy/FlightVillagers";
    private static final String PIGLIN_HOOK = "com/xy177/delightoflightlegacy/FlightLoot";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !(TRADES.equals(transformedName) || PRICES.equals(transformedName)
            || PIGLIN.equals(transformedName))) {
            return bytes;
        }
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (MethodNode method : type.methods) {
            if (TRADES.equals(transformedName) && method.name.equals("load") && method.desc.equals("()V")) {
                addBook(type, method);
            } else if (PRICES.equals(transformedName) && method.name.equals("applyPrices")) {
                discount(method);
            } else if (PIGLIN.equals(transformedName) && method.name.equals("loves")) {
                addLikedItems(method);
            }
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        type.accept(writer);
        return writer.toByteArray();
    }

    private static void addBook(ClassNode type, MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.RETURN) {
                InsnList code = new InsnList();
                code.add(new FieldInsnNode(Opcodes.GETSTATIC, type.name, "LEVELS", "Ljava/util/Map;"));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VILLAGERS, "addBookTrade", "(Ljava/util/Map;)V", false));
                method.instructions.insertBefore(insn, code);
            }
        }
    }

    private static void discount(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode && ((MethodInsnNode) insn).name.equals("setSpecialPrice")) {
                InsnList code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VILLAGERS, "discount",
                    "(ILnet/minecraft/entity/passive/EntityVillager;)I", false));
                method.instructions.insertBefore(insn, code);
            }
        }
    }

    private static void addLikedItems(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.IRETURN) {
                InsnList code = new InsnList();
                code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PIGLIN_HOOK, "piglinLikes",
                    "(Lnet/minecraft/item/ItemStack;)Z", false));
                code.add(new InsnNode(Opcodes.IOR));
                method.instructions.insertBefore(insn, code);
            }
        }
    }
}
