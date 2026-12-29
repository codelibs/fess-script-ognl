/*
 * Copyright 2012-2025 CodeLibs Project and the Others.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language
 * governing permissions and limitations under the License.
 */
package org.codelibs.fess.script.ognl;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ognl.DefaultPropertyResolver;
import ognl.PropertyAccessKind;
import ognl.PropertyCandidate;

/**
 * Reads a property whose name differs from the getter's only in case, as OGNL did up to 3.4.16.
 * <p>
 * OGNL 3.4.17 made property names case sensitive, which would turn an existing
 * {@code author.emailaddress} into a failure. When the name as written finds no method, the
 * correctly cased name is looked up and OGNL's own resolution runs for that one, so nothing becomes
 * reachable that the correct spelling does not reach: {@code MemberAccess} and the blocked methods
 * apply as usual. Ignoring the case applies to reading only; assigning needs the exact name.
 * <p>
 * Assigning also reaches only setters and fields. OGNL would otherwise invoke a method that merely has
 * the assigned name, and it does so without its blocked method list.
 */
public class CaseInsensitivePropertyResolver extends DefaultPropertyResolver {

    private static final String[] GETTER_PREFIXES = { "get", "has", "is" };

    /**
     * Creates a new resolver.
     */
    public CaseInsensitivePropertyResolver() {
        super();
    }

    @Override
    public List<PropertyCandidate> candidates(final Class<?> targetClass, final String propertyName, final PropertyAccessKind kind) {
        final List<PropertyCandidate> exact = super.candidates(targetClass, propertyName, kind);
        if (kind == PropertyAccessKind.WRITE) {
            return exact.stream().filter(c -> c.step() != PropertyCandidate.Step.LENIENT).toList();
        }
        if (kind != PropertyAccessKind.READ || exact.stream().anyMatch(c -> c.step() != PropertyCandidate.Step.FIELD)) {
            return exact;
        }
        final String name = findName(targetClass, propertyName);
        if (name == null) {
            return exact;
        }
        // as before, a getter in another case comes ahead of a field of the exact name
        final List<PropertyCandidate> candidates = new ArrayList<>(super.candidates(targetClass, name, kind));
        candidates.removeIf(c -> c.step() == PropertyCandidate.Step.FIELD);
        candidates.addAll(exact);
        return candidates;
    }

    private static String findName(final Class<?> targetClass, final String propertyName) {
        // sorted, because getMethods() has no order and two names may differ only in case
        final List<String> methodNames = Arrays.stream(targetClass.getMethods())
                .filter(m -> m.getParameterCount() == 0)
                .map(Method::getName)
                .filter(n -> !n.startsWith("set"))
                .sorted()
                .toList();
        // a method of that name wins over a getter for it
        for (final String methodName : methodNames) {
            if (methodName.equalsIgnoreCase(propertyName)) {
                return methodName;
            }
        }
        for (final String methodName : methodNames) {
            for (final String prefix : GETTER_PREFIXES) {
                if (methodName.equalsIgnoreCase(prefix + propertyName)) {
                    return methodName.substring(prefix.length());
                }
            }
        }
        return null;
    }
}
