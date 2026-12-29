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

import org.codelibs.fess.exception.ScriptEngineException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class CaseInsensitivePropertyResolverTest extends UnitScriptTestCase {

    public static class Author {
        public final String label = "field";

        private final String mailbox = "private";

        public String getEmailAddress() {
            return "taro@example.com";
        }

        public String getURL() {
            return "http://example.com/";
        }

        public String getMailBox() {
            return "inbox";
        }

        public String getLABEL() {
            return "getter";
        }

        public boolean isActive() {
            return true;
        }

        public boolean hasChildren() {
            return false;
        }

        public void setNickName(final String nickName) {
            throw new IllegalStateException("must not be called");
        }

        String getSecret() {
            return "secret";
        }
    }

    public static class Recorder {
        public String field;

        private String name;

        private String appended;

        public void append(final String value) {
            appended = value;
        }

        public Recorder setName(final String value) {
            name = value;
            return this;
        }
    }

    private static Object evaluate(final String mode, final String expression) {
        final OgnlEngine engine = new OgnlEngine();
        engine.setMode(mode);
        engine.init();
        final Map<String, Object> params = new HashMap<>();
        params.put("author", new Author());
        params.put("text", "Hello");
        params.put("map", Map.of("Key", "value"));
        return engine.evaluate(expression, params);
    }

    private static void assertFails(final String mode, final String expression) {
        Assertions.assertThrows(ScriptEngineException.class, () -> evaluate(mode, expression), mode + " " + expression);
    }

    @Test
    public void test_propertyNameIgnoresCase() {
        for (final String mode : new String[] { "compat", "strict" }) {
            assertEquals("taro@example.com", evaluate(mode, "author.emailAddress"));
            assertEquals("taro@example.com", evaluate(mode, "author.emailaddress"));
            assertEquals("taro@example.com", evaluate(mode, "author.EMAILADDRESS"));
            assertEquals("taro@example.com", evaluate(mode, "author.getemailaddress"));
            assertEquals("taro@example.com", evaluate(mode, "author[\"emailaddress\"]"));
            assertEquals("http://example.com/", evaluate(mode, "author.url"));
            assertEquals(true, evaluate(mode, "author.ACTIVE"));
            assertEquals(false, evaluate(mode, "author.Children"));
            assertEquals(5, evaluate(mode, "text.Length"));
            assertEquals("HELLO", evaluate(mode, "text.touppercase"));
        }
    }

    @Test
    public void test_getterComesBeforeFieldAsBefore() {
        // a private field of the same name does not hide the getter
        assertEquals("inbox", evaluate("compat", "author.mailbox"));
        // nor does a public one, but it still answers when no getter matches in any case
        assertEquals("getter", evaluate("compat", "author.label"));
    }

    @Test
    public void test_otherNamesStayCaseSensitive() {
        assertEquals("value", evaluate("compat", "map.Key"));
        assertNull(evaluate("compat", "map.key"));
        assertFails("compat", "text.TOUPPERCASE()");
        assertFails("compat", "author.unknown");
        assertFails("compat", "author.nickname");
        assertFails("compat", "author.nickname = \"x\"");
    }

    @Test
    public void test_restrictionsStillApply() {
        for (final String mode : new String[] { "compat", "strict" }) {
            assertFails(mode, "author.secret");
            assertFails(mode, "author.SECRET");
            // the reflective call OGNL rejects since CVE-2026-113730
            assertFails(mode, "text.class.getMethod(\"length\", null).invoke(text, null)");
        }
        // a member OGNL blocks stays blocked however the property name is spelled
        assertEquals(true, evaluate("compat", "author.class.methods.length > 0"));
        assertFails("compat", "author.class.methods[0].name");
        assertFails("compat", "author.class.methods[0].NAME");
        // java.lang.Class is on the strict mode deny list
        assertEquals(Author.class.getName(), evaluate("compat", "author.class.NAME"));
        assertFails("strict", "author.class.NAME");
    }

    @Test
    public void test_assignmentReachesOnlySettersAndFields() {
        for (final String mode : new String[] { "compat", "strict" }) {
            final OgnlEngine engine = new OgnlEngine();
            engine.setMode(mode);
            engine.init();
            final Recorder recorder = new Recorder();
            final Map<String, Object> params = new HashMap<>();
            params.put("recorder", recorder);

            engine.evaluate("recorder.name = \"a\"", params);
            assertEquals(mode, "a", recorder.name);
            engine.evaluate("recorder.field = \"b\"", params);
            assertEquals(mode, "b", recorder.field);
            // assigning to the name of another method would invoke it without OGNL's blocked method list
            Assertions.assertThrows(ScriptEngineException.class, () -> engine.evaluate("recorder.append = \"c\"", params), mode);
            assertNull(mode, recorder.appended);
        }
    }
}
