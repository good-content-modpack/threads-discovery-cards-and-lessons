package com.goodcontent.threads;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;

final class ReflectionBoundaryTest {
    private static byte[] fixture(Consumer<MethodVisitor> body) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "sample/Fixture", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_STATIC, "sample", "()V", null, null);
        method.visitCode(); body.accept(method); method.visitInsn(Opcodes.RETURN); method.visitMaxs(2, 0); method.visitEnd(); writer.visitEnd();
        return writer.toByteArray();
    }

    @Test void recognizesOwnerAndSymbolRatherThanSourceSpelling() {
        assertFalse(ReflectionBoundary.violations(fixture(m -> {
            m.visitLdcInsn("java.lang.String");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Class", "forName", "(Ljava/lang/String;)Ljava/lang/Class;", false);
            m.visitInsn(Opcodes.POP);
        })).isEmpty());
        assertFalse(ReflectionBoundary.violations(fixture(m -> {
            m.visitLdcInsn(Type.getType(String.class));
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getDeclaredMethods", "()[Ljava/lang/reflect/Method;", false);
            m.visitInsn(Opcodes.POP);
        })).isEmpty());
        byte[] harmless = fixture(m -> {
            m.visitLdcInsn("Class.forName and java.lang.reflect"); m.visitInsn(Opcodes.POP);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "sample/Resource", "getField", "()V", false);
        });
        assertTrue(ReflectionBoundary.violations(harmless).isEmpty());
    }
}
