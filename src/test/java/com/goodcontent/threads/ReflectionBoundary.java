package com.goodcontent.threads;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.objectweb.asm.*;

/** Standalone classfile inspection; never loads the classes under review. */
public final class ReflectionBoundary {
    private ReflectionBoundary() {}
    public static void main(String[] roots) throws Exception {
        int count = 0;
        for (String root : roots) {
            Path dir = Path.of(root);
            if (!Files.isDirectory(dir)) continue;
            try (var files = Files.walk(dir)) {
                for (var path : files.filter(file -> file.toString().endsWith(".class")).sorted().toList()) {
                    var violations = violations(Files.readAllBytes(path));
                    if (!violations.isEmpty()) throw new IllegalStateException(path + ": " + violations);
                    count++;
                }
            }
        }
        if (count == 0) throw new IllegalStateException("Reflection check received no classfiles");
        System.out.println("Reflection boundary passed for " + count + " classes");
    }

    private static final Pattern DESCRIPTOR_TYPES = Pattern.compile("L([^;]+);");
    private static final Pattern CLASS_REFLECTION = Pattern.compile("(?:forName|newInstance|get(?:Declared)?(?:Field|Method|Constructor|Annotation)s?|get(?:Declared)?Classes)");

    static List<String> violations(byte[] bytes) {
        var failures = new ArrayList<String>();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public FieldVisitor visitField(int access, String name, String desc, String sig, Object initial) {
                if (forbiddenDescriptor(desc)) failures.add(name + desc);
                return null;
            }
            @Override public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exceptions) {
                if (forbiddenDescriptor(desc)) failures.add(name + desc);
                return new MethodVisitor(Opcodes.ASM9) {
                    private void member(String owner, String name, String desc) {
                        if (forbiddenOwner(owner) || forbiddenDescriptor(desc)
                                || (owner.equals("java/lang/Class") && CLASS_REFLECTION.matcher(name).matches())
                                || (owner.equals("java/lang/ClassLoader") && name.equals("loadClass"))) failures.add(owner + '.' + name + desc);
                    }
                    private void operand(Object value) {
                        if (value instanceof Handle h) member(h.getOwner(), h.getName(), h.getDesc());
                        if (value instanceof Type t && forbiddenDescriptor(t.getDescriptor())) failures.add(t.getDescriptor());
                    }
                    @Override public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) { member(owner, name, desc); }
                    @Override public void visitFieldInsn(int opcode, String owner, String name, String desc) { member(owner, name, desc); }
                    @Override public void visitTypeInsn(int opcode, String type) { if (forbiddenOwner(type) || forbiddenDescriptor(type)) failures.add(type); }
                    @Override public void visitLdcInsn(Object value) { operand(value); }
                    @Override public void visitInvokeDynamicInsn(String name, String desc, Handle bootstrap, Object... args) {
                        boolean compiler = bootstrap.getTag() == Opcodes.H_INVOKESTATIC && switch (bootstrap.getOwner()) {
                            case "java/lang/invoke/LambdaMetafactory" -> bootstrap.getName().equals("metafactory") || bootstrap.getName().equals("altMetafactory");
                            case "java/lang/invoke/StringConcatFactory" -> bootstrap.getName().equals("makeConcat") || bootstrap.getName().equals("makeConcatWithConstants");
                            case "java/lang/runtime/ObjectMethods" -> bootstrap.getName().equals("bootstrap");
                            default -> false;
                        };
                        if (!compiler) operand(bootstrap);
                        for (Object arg : args) operand(arg);
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return List.copyOf(failures);
    }

    private static boolean forbiddenDescriptor(String desc) {
        return DESCRIPTOR_TYPES.matcher(desc).results().anyMatch(m -> forbiddenOwner(m.group(1)));
    }
    private static boolean forbiddenOwner(String owner) {
        return owner.startsWith("java/lang/reflect/") || owner.startsWith("kotlin/reflect/") || owner.equals("java/lang/invoke/VarHandle")
                || owner.equals("java/lang/invoke/MethodHandles") || owner.startsWith("java/lang/invoke/MethodHandles$")
                || owner.equals("sun/misc/Unsafe") || owner.equals("jdk/internal/misc/Unsafe");
    }
}
