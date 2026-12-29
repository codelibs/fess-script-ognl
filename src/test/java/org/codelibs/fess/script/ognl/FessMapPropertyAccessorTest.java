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

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

public class FessMapPropertyAccessorTest extends UnitScriptTestCase {

    private static Object evaluate(final String mode, final String expression, final Map<String, Object> file) {
        final OgnlEngine engine = new OgnlEngine();
        engine.setMode(mode);
        engine.init();
        final Map<String, Object> params = new HashMap<>();
        params.put("file", file);
        return engine.evaluate(expression, params);
    }

    @Test
    public void test_keyComesBeforeMapProperty() {
        final Map<String, Object> file = new HashMap<>();
        file.put("size", 12345L);
        file.put("keys", "a");
        file.put("values", "b");
        file.put("isEmpty", "c");
        file.put("name", "test.txt");
        for (final String mode : new String[] { "compat", "strict" }) {
            assertEquals(12345L, evaluate(mode, "file.size", file));
            assertEquals(12345L, evaluate(mode, "file[\"size\"]", file));
            assertEquals("a", evaluate(mode, "file.keys", file));
            assertEquals("b", evaluate(mode, "file.values", file));
            assertEquals("c", evaluate(mode, "file.isEmpty", file));
            // the method is still the way to ask the map itself
            assertEquals(5, evaluate(mode, "file.size()", file));
        }
    }

    @Test
    public void test_mapPropertyOfSortedMapWithOtherKeys() {
        final Map<Integer, String> numbered = new TreeMap<>(Map.of(1, "a"));
        final OgnlEngine engine = new OgnlEngine();
        engine.init();
        // the map cannot even be asked whether it has a String key
        assertEquals(1, engine.evaluate("numbered.size", Map.of("numbered", numbered)));
        assertEquals(false, engine.evaluate("numbered.isEmpty", Map.of("numbered", numbered)));
    }

    @Test
    public void test_keyWithoutValueIsNull() {
        final Map<String, Object> folder = new HashMap<>();
        folder.put("size", null);
        assertNull(evaluate("compat", "file.size", folder));
    }

    @Test
    public void test_mapPropertyWithoutSuchKey() {
        final Map<String, Object> file = new HashMap<>();
        file.put("name", "test.txt");
        for (final String mode : new String[] { "compat", "strict" }) {
            assertEquals(1, evaluate(mode, "file.size", file));
            assertEquals(false, evaluate(mode, "file.isEmpty", file));
        }
    }
}
