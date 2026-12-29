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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import ognl.Ognl;
import ognl.OgnlException;

public class NullSafeNavigationTest {

    private static Object evaluate(final String expression) throws OgnlException {
        final Map<String, Object> file = new HashMap<>();
        file.put("description", null);
        file.put("contents", "body");
        final Map<String, Object> params = new HashMap<>();
        params.put("file", file);
        params.put("nul", null);
        params.put("items", Arrays.asList(file, null));
        final Object tree = NullSafeNavigation.apply(Ognl.parseExpression(expression));
        return Ognl.getValue(tree, Ognl.createDefaultContext(params).withValues(params), params);
    }

    @Test
    public void test_propertyOfNullIsNull() throws Exception {
        for (final String expression : new String[] { "nul.a", "nul.a.b.c", "#nul.a", "file.description.a", "nul[0]", "nul[\"a\"]",
                "file.description[0]", "file.description.a.length()", "nul.a.toString()", ":[#this.description.a](file)",
                ":[file.description.a](#root)", "#f = :[#this.a.b], #f(nul)" }) {
            assertNull(evaluate(expression), expression);
        }
        assertEquals(false, evaluate("\"a\" in nul.a"));
        assertEquals("null\nbody", evaluate("file.description+\"\\n\"+file.contents"));
        assertEquals("none", evaluate("file.description.a == null ? \"none\" : file.contents"));
    }

    @Test
    public void test_indexOfNullIsNotEvaluated() throws Exception {
        assertNull(evaluate("nul[#x = 1], #x"));
        assertNull(evaluate("nul[1 / 0]"));
    }

    @Test
    public void test_otherUsesOfNullStillFail() {
        // a method call, a property outside a chain, and an assignment
        for (final String expression : new String[] { "file.description.length()", "items.{description}", "nul.a = 1", "nul.a.b = 1",
                "file.description.a.b = 1", "file.description[0] = 1", "file.(nul.a.b = 1)" }) {
            assertThrows(OgnlException.class, () -> evaluate(expression), expression);
        }
    }

    @Test
    public void test_projectionOfNullStillFails() {
        assertThrows(NullPointerException.class, () -> evaluate("nul.{name}"));
    }

    @Test
    public void test_safeNavigationOperatorKeepsItsMeaning() throws Exception {
        assertNull(evaluate("file.description?.toString()"));
        assertNull(evaluate("file.description?.{name}"));
        assertEquals("body", evaluate("file?.contents.toString()"));
    }
}
