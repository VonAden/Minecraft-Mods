package com.example.simpleheal;

import static org.junit.jupiter.api.Assertions.*;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Reads bytecode without bootstrapping Minecraft. Fails when a version changes an injection target or argument type. */
class GuardHookTest {
    private ClassNode read(String internalName) throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(internalName + ".class")) {
            assertNotNull(stream, internalName);
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_CODE);
            return node;
        }
    }
    private Map<String, Object> values(AnnotationNode annotation) {
        Map<String, Object> result = new HashMap<>();
        for (int i = 0; i < annotation.values.size(); i += 2)
            result.put((String) annotation.values.get(i), annotation.values.get(i + 1));
        return result;
    }
    @Test void injectionTargetsMatchMinecraft263() throws Exception {
        int checked = 0;
        try (var paths = Files.list(Path.of("src/main/java/com/example/simpleheal/mixin"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                String name = path.getFileName().toString().replace(".java", "");
                ClassNode mixin = read("com/example/simpleheal/mixin/" + name);
                AnnotationNode annotation = mixin.invisibleAnnotations.stream()
                    .filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
                @SuppressWarnings("unchecked")
                List<Type> targets = (List<Type>) values(annotation).get("value");
                ClassNode target = read(targets.getFirst().getInternalName());
                for (MethodNode handler : mixin.methods) {
                    if (handler.visibleAnnotations == null) continue;
                    for (AnnotationNode injection : handler.visibleAnnotations) {
                        if (!injection.desc.endsWith("/Inject;")) continue;
                        @SuppressWarnings("unchecked")
                        List<String> selectors = (List<String>) values(injection).get("method");
                        for (String selector : selectors) {
                            List<MethodNode> matches = target.methods.stream().filter(m ->
                                selector.equals(m.name) || selector.equals(m.name + m.desc)).toList();
                            assertEquals(1, matches.size(), name + ": " + selector);
                            Type[] actual = Type.getArgumentTypes(matches.getFirst().desc);
                            Type[] supplied = Type.getArgumentTypes(handler.desc);
                            assertTrue(supplied.length == 1 || supplied.length == actual.length + 1, name);
                            if (supplied.length > 1)
                                for (int i = 0; i < actual.length; i++) assertEquals(actual[i], supplied[i], name);
                            Type returnType = Type.getReturnType(matches.getFirst().desc);
                            String callback = returnType.equals(Type.VOID_TYPE) ? "CallbackInfo" : "CallbackInfoReturnable";
                            assertTrue(supplied[supplied.length - 1].getClassName().endsWith("." + callback), name);
                            checked++;
                        }
                    }
                }
            }
        }
        assertTrue(checked >= 18, "Expected all protection hooks to be verified; found " + checked);
    }
}
