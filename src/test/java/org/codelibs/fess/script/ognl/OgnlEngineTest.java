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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.codelibs.fess.exception.JobProcessingException;
import org.codelibs.fess.exception.ScriptEngineException;
import org.codelibs.fess.util.ComponentUtil;
import org.codelibs.fess.script.ognl.UnitScriptTestCase;
import org.codelibs.fess.script.ScriptEngine;

public class OgnlEngineTest extends UnitScriptTestCase {
    public OgnlEngine ognlEngine;

    @Override
    protected String prepareConfigFile() {
        return "test_app.xml";
    }

    @Override
    protected boolean isSuppressTestCaseTransaction() {
        return true;
    }

    @Override
    public void setUp(TestInfo testInfo) throws Exception {
        super.setUp(testInfo);
        ognlEngine = new OgnlEngine();
    }

    @Override
    public void tearDown(TestInfo testInfo) throws Exception {
        ComponentUtil.setFessConfig(null);
        super.tearDown(testInfo);
    }

    // ========================================
    // Basic Tests
    // ========================================

    @Test
    public void test_evaluate_basicLiterals() {
        final Map<String, Object> params = new HashMap<>();

        // Empty and null cases
        assertNull(ognlEngine.evaluate("", params));
        assertNull(ognlEngine.evaluate("   ", params));
        assertNull(ognlEngine.evaluate(null, params));

        // String literals
        assertEquals("", ognlEngine.evaluate("''", params));
        assertEquals("hello", ognlEngine.evaluate("'hello'", params));
        assertEquals("hello", ognlEngine.evaluate("\"hello\"", params));

        // Numeric literals
        assertEquals(1, ognlEngine.evaluate("1", params));
        assertEquals(123, ognlEngine.evaluate("123", params));
        assertEquals(-456, ognlEngine.evaluate("-456", params));
        assertEquals(3.14, ognlEngine.evaluate("3.14", params));

        // Boolean literals
        assertEquals(true, ognlEngine.evaluate("true", params));
        assertEquals(false, ognlEngine.evaluate("false", params));

        // Null literal
        assertNull(ognlEngine.evaluate("null", params));
    }

    @Test
    public void test_evaluate_variableSubstitution() {
        final Map<String, Object> params = new HashMap<>();

        params.put("test", "123");
        assertEquals("123", ognlEngine.evaluate("test", params));

        params.put("name", "John");
        assertEquals("John", ognlEngine.evaluate("name", params));

        params.put("count", 42);
        assertEquals(42, ognlEngine.evaluate("count", params));

        params.put("flag", true);
        assertEquals(true, ognlEngine.evaluate("flag", params));
    }

    @Test
    public void test_evaluate_nullParamMap() {
        // Mirrors GroovyEngine: a null paramMap is treated as an empty map.
        assertEquals(123, ognlEngine.evaluate("123", null));
        assertNull(ognlEngine.evaluate("nosuchvariable", null));
    }

    @Test
    public void test_evaluate_emptyParamMap() {
        final Map<String, Object> params = new HashMap<>();

        assertEquals(100, ognlEngine.evaluate("100", params));
        assertEquals("test", ognlEngine.evaluate("'test'", params));
    }

    @Test
    public void test_evaluate_multipleParameters() {
        final Map<String, Object> params = new HashMap<>();
        params.put("firstName", "John");
        params.put("lastName", "Doe");
        params.put("age", 30);

        assertEquals("John", ognlEngine.evaluate("firstName", params));
        assertEquals("Doe", ognlEngine.evaluate("lastName", params));
        assertEquals(30, ognlEngine.evaluate("age", params));
    }

    // ========================================
    // String Operations Tests
    // ========================================

    @Test
    public void test_evaluate_stringOperations() {
        final Map<String, Object> params = new HashMap<>();
        params.put("test", "123");
        params.put("str1", "Hello");
        params.put("str2", "World");

        // String concatenation
        assertEquals("test123", ognlEngine.evaluate("\"test\" + test", params));
        assertEquals("HelloWorld", ognlEngine.evaluate("str1 + str2", params));
        assertEquals("Hello World", ognlEngine.evaluate("str1 + ' ' + str2", params));
    }

    @Test
    public void test_evaluate_stringMethods() {
        final Map<String, Object> params = new HashMap<>();
        params.put("text", "Hello World");

        // String method invocations
        assertEquals(11, ognlEngine.evaluate("text.length()", params));
        assertEquals("HELLO WORLD", ognlEngine.evaluate("text.toUpperCase()", params));
        assertEquals("hello world", ognlEngine.evaluate("text.toLowerCase()", params));
        assertEquals("Hello", ognlEngine.evaluate("text.substring(0, 5)", params));
        assertEquals(true, ognlEngine.evaluate("text.startsWith('Hello')", params));
        assertEquals(true, ognlEngine.evaluate("text.endsWith('World')", params));
        assertEquals(true, ognlEngine.evaluate("text.contains('lo Wo')", params));
        assertEquals("Hi World", ognlEngine.evaluate("text.replace('Hello', 'Hi')", params));
    }

    // ========================================
    // Arithmetic Operations Tests
    // ========================================

    @Test
    public void test_evaluate_arithmeticOperations() {
        final Map<String, Object> params = new HashMap<>();
        params.put("a", 10);
        params.put("b", 3);

        // Basic arithmetic
        assertEquals(13, ognlEngine.evaluate("a + b", params));
        assertEquals(7, ognlEngine.evaluate("a - b", params));
        assertEquals(30, ognlEngine.evaluate("a * b", params));
        assertEquals(3, ognlEngine.evaluate("a / b", params));
        assertEquals(1, ognlEngine.evaluate("a % b", params));

        // Complex expressions
        assertEquals(23, ognlEngine.evaluate("a + b * 4 + 1", params));
        assertEquals(52, ognlEngine.evaluate("(a + b) * 4", params));
    }

    @Test
    public void test_evaluate_mathOperations() {
        final Map<String, Object> params = new HashMap<>();
        params.put("x", 16.0);
        params.put("y", -5.5);

        // Math class methods
        assertEquals(4.0, ognlEngine.evaluate("@Math@sqrt(x)", params));
        assertEquals(5.5, ognlEngine.evaluate("@Math@abs(y)", params));
        assertEquals(16, ognlEngine.evaluate("@Math@max(10, 16)", params));
        assertEquals(10, ognlEngine.evaluate("@Math@min(10, 16)", params));
    }

    // ========================================
    // Boolean and Comparison Tests
    // ========================================

    @Test
    public void test_evaluate_comparisonOperations() {
        final Map<String, Object> params = new HashMap<>();
        params.put("a", 10);
        params.put("b", 20);
        params.put("c", 10);

        // Comparison operators
        assertEquals(true, ognlEngine.evaluate("a < b", params));
        assertEquals(false, ognlEngine.evaluate("a > b", params));
        assertEquals(true, ognlEngine.evaluate("a <= c", params));
        assertEquals(true, ognlEngine.evaluate("a >= c", params));
        assertEquals(true, ognlEngine.evaluate("a == c", params));
        assertEquals(false, ognlEngine.evaluate("a == b", params));
        assertEquals(true, ognlEngine.evaluate("a != b", params));
    }

    @Test
    public void test_evaluate_logicalOperations() {
        final Map<String, Object> params = new HashMap<>();
        params.put("flag1", true);
        params.put("flag2", false);

        // Logical operators
        assertEquals(false, ognlEngine.evaluate("flag1 && flag2", params));
        assertEquals(true, ognlEngine.evaluate("flag1 || flag2", params));
        assertEquals(false, ognlEngine.evaluate("!flag1", params));
        assertEquals(true, ognlEngine.evaluate("!flag2", params));

        // Complex logical expressions
        assertEquals(true, ognlEngine.evaluate("flag1 && !flag2", params));
        assertEquals(false, ognlEngine.evaluate("!flag1 || flag2", params));
    }

    @Test
    public void test_evaluate_ternaryOperator() {
        final Map<String, Object> params = new HashMap<>();
        params.put("age", 25);
        params.put("score", 85);

        // Ternary conditional operator
        assertEquals("adult", ognlEngine.evaluate("age >= 20 ? 'adult' : 'minor'", params));
        assertEquals("pass", ognlEngine.evaluate("score >= 60 ? 'pass' : 'fail'", params));

        params.put("age", 15);
        params.put("score", 45);
        assertEquals("minor", ognlEngine.evaluate("age >= 20 ? 'adult' : 'minor'", params));
        assertEquals("fail", ognlEngine.evaluate("score >= 60 ? 'pass' : 'fail'", params));
    }

    // ========================================
    // Collection Operations Tests
    // ========================================

    @Test
    public void test_evaluate_listOperations() {
        final Map<String, Object> params = new HashMap<>();
        List<String> names = Arrays.asList("Alice", "Bob", "Charlie");
        params.put("names", names);

        // List access
        assertEquals("Alice", ognlEngine.evaluate("names[0]", params));
        assertEquals("Bob", ognlEngine.evaluate("names[1]", params));
        assertEquals("Charlie", ognlEngine.evaluate("names[2]", params));

        // List size
        assertEquals(3, ognlEngine.evaluate("names.size", params));
    }

    @Test
    public void test_evaluate_arrayOperations() {
        final Map<String, Object> params = new HashMap<>();
        int[] numbers = { 10, 20, 30, 40, 50 };
        params.put("numbers", numbers);

        // Array access
        assertEquals(10, ognlEngine.evaluate("numbers[0]", params));
        assertEquals(30, ognlEngine.evaluate("numbers[2]", params));
        assertEquals(50, ognlEngine.evaluate("numbers[4]", params));

        // Array length
        assertEquals(5, ognlEngine.evaluate("numbers.length", params));
    }

    @Test
    public void test_evaluate_mapOperations() {
        final Map<String, Object> params = new HashMap<>();
        Map<String, Object> userData = new HashMap<>();
        userData.put("name", "John");
        userData.put("age", 30);
        userData.put("city", "Tokyo");
        params.put("user", userData);

        // Map access using brackets
        assertEquals("John", ognlEngine.evaluate("user['name']", params));
        assertEquals(30, ognlEngine.evaluate("user['age']", params));
        assertEquals("Tokyo", ognlEngine.evaluate("user['city']", params));

        // Map size
        assertEquals(3, ognlEngine.evaluate("user.size", params));
    }

    // ========================================
    // Object Property Access Tests
    // ========================================

    @Test
    public void test_evaluate_objectPropertyAccess() {
        final Map<String, Object> params = new HashMap<>();
        TestPerson person = new TestPerson("Alice", 28);
        params.put("person", person);

        // Property access
        assertEquals("Alice", ognlEngine.evaluate("person.name", params));
        assertEquals(28, ognlEngine.evaluate("person.age", params));

        // Method invocation
        assertEquals("Alice (28)", ognlEngine.evaluate("person.getInfo()", params));
    }

    @Test
    public void test_evaluate_nestedPropertyAccess() {
        final Map<String, Object> params = new HashMap<>();
        TestAddress address = new TestAddress("Tokyo", "Japan");
        TestPerson person = new TestPerson("Bob", 35);
        person.setAddress(address);
        params.put("person", person);

        // Nested property access
        assertEquals("Tokyo", ognlEngine.evaluate("person.address.city", params));
        assertEquals("Japan", ognlEngine.evaluate("person.address.country", params));
    }

    // ========================================
    // Container Integration Tests
    // ========================================

    @Test
    public void test_evaluate_containerAccess() {
        final Map<String, Object> params = new HashMap<>();

        // Verify that the container is accessible in expressions
        assertNotNull(ognlEngine.evaluate("container", params));

        // The container should be a LaContainer instance
        Object container = ognlEngine.evaluate("container", params);
        assertNotNull(container);
    }

    // ========================================
    // Error Handling Tests
    // ========================================

    @Test
    public void test_evaluate_invalidExpression() {
        final Map<String, Object> params = new HashMap<>();

        // Invalid OGNL syntax is reported, not answered with null: null is what a valid
        // expression returns when it evaluates to nothing, so the two have to differ.
        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class,
                () -> ognlEngine.evaluate("this is not valid ognl @#$%", params));
        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> ognlEngine.evaluate("a +", params));
        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class,
                () -> ognlEngine.evaluate("(unclosed parenthesis", params));
    }

    @Test
    public void test_evaluate_anExpressionThatEvaluatesToNullIsNotAFailure() {
        // The reason the failure could not be reported before: both outcomes were null.
        assertNull(ognlEngine.evaluate("null", new HashMap<>()));
    }

    @Test
    public void test_evaluate_undefinedVariable() {
        final Map<String, Object> params = new HashMap<>();

        // Accessing undefined variable should return null and log warning
        assertNull(ognlEngine.evaluate("undefinedVariable", params));
        assertNull(ognlEngine.evaluate("foo.bar.baz", params));
    }

    @Test
    public void test_evaluate_jobProcessingException() {
        final Map<String, Object> params = new HashMap<>();

        // Put a special object that throws JobProcessingException when accessed
        params.put("errorObj", new Object() {
            @Override
            public String toString() {
                throw new JobProcessingException("Test job processing error");
            }
        });

        // JobProcessingException should be re-thrown, not caught
        try {
            ognlEngine.evaluate("errorObj.toString()", params);
            fail("Should throw JobProcessingException");
        } catch (JobProcessingException e) {
            assertEquals("Test job processing error", e.getMessage());
        }
    }

    @Test
    public void test_evaluate_divisionByZero() {
        final Map<String, Object> params = new HashMap<>();

        // Division by zero is reported and logged
        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> ognlEngine.evaluate("10 / 0", params));
    }

    // ========================================
    // Special Characters and Unicode Tests
    // ========================================

    @Test
    public void test_evaluate_specialCharacters() {
        final Map<String, Object> params = new HashMap<>();
        params.put("special", "Hello\nWorld\t!");

        assertEquals("Hello\nWorld\t!", ognlEngine.evaluate("special", params));
    }

    @Test
    public void test_evaluate_unicodeCharacters() {
        final Map<String, Object> params = new HashMap<>();
        params.put("japanese", "こんにちは");
        params.put("emoji", "😀🎉");
        params.put("chinese", "你好");

        assertEquals("こんにちは", ognlEngine.evaluate("japanese", params));
        assertEquals("😀🎉", ognlEngine.evaluate("emoji", params));
        assertEquals("你好", ognlEngine.evaluate("chinese", params));

        // Unicode in expressions
        assertEquals("こんにちは世界", ognlEngine.evaluate("japanese + '世界'", params));
    }

    // ========================================
    // Complex Expression Tests
    // ========================================

    @Test
    public void test_evaluate_complexExpression() {
        final Map<String, Object> params = new HashMap<>();
        params.put("price", 1000);
        params.put("quantity", 5);
        params.put("taxRate", 0.1);
        params.put("discount", 100);

        // Complex calculation
        Object result = ognlEngine.evaluate("(price * quantity * (1 + taxRate)) - discount", params);
        assertEquals(5400.0, ((Number) result).doubleValue(), 0.001);
    }

    @Test
    public void test_evaluate_nestedExpressions() {
        final Map<String, Object> params = new HashMap<>();
        params.put("a", 5);
        params.put("b", 10);
        params.put("c", 15);

        // Nested ternary operators - a=5, b=10, c=15: a > b is false, b > c is false, so result is "low"
        assertEquals("low", ognlEngine.evaluate("a > b ? 'high' : (b > c ? 'medium' : 'low')", params));

        // a=12, b=10, c=15: a > b is true, so result is "high"
        params.put("a", 12);
        assertEquals("high", ognlEngine.evaluate("a > b ? 'high' : (b > c ? 'medium' : 'low')", params));
    }

    // ========================================
    // Collection Projection Tests (OGNL-specific)
    // ========================================

    @Test
    public void test_evaluate_collectionProjection() {
        final Map<String, Object> params = new HashMap<>();
        List<TestPerson> people = Arrays.asList(new TestPerson("Alice", 25), new TestPerson("Bob", 30), new TestPerson("Charlie", 35));
        params.put("people", people);

        // Projection: extract names from list
        Object result = ognlEngine.evaluate("people.{name}", params);
        assertNotNull(result);
        assertTrue(result instanceof List);
        List<?> names = (List<?>) result;
        assertEquals(3, names.size());
        assertEquals("Alice", names.get(0));
        assertEquals("Bob", names.get(1));
        assertEquals("Charlie", names.get(2));

        // Projection: extract ages
        Object ages = ognlEngine.evaluate("people.{age}", params);
        assertNotNull(ages);
        assertTrue(ages instanceof List);
        List<?> ageList = (List<?>) ages;
        assertEquals(3, ageList.size());
        assertEquals(25, ageList.get(0));
        assertEquals(30, ageList.get(1));
        assertEquals(35, ageList.get(2));
    }

    @Test
    public void test_evaluate_collectionSelection() {
        final Map<String, Object> params = new HashMap<>();
        List<TestPerson> people = Arrays.asList(new TestPerson("Alice", 25), new TestPerson("Bob", 30), new TestPerson("Charlie", 35));
        params.put("people", people);

        // Selection: filter people with age > 28
        Object result = ognlEngine.evaluate("people.{? #this.age > 28}", params);
        assertNotNull(result);
        assertTrue(result instanceof List);
        List<?> filtered = (List<?>) result;
        assertEquals(2, filtered.size());

        // First selection: get first match
        Object first = ognlEngine.evaluate("people.{^ #this.age > 28}", params);
        assertNotNull(first);
        assertTrue(first instanceof List);
        List<?> firstList = (List<?>) first;
        assertEquals(1, firstList.size());
        assertEquals("Bob", ((TestPerson) firstList.get(0)).getName());

        // Last selection: get last match
        Object last = ognlEngine.evaluate("people.{$ #this.age > 28}", params);
        assertNotNull(last);
        assertTrue(last instanceof List);
        List<?> lastList = (List<?>) last;
        assertEquals(1, lastList.size());
        assertEquals("Charlie", ((TestPerson) lastList.get(0)).getName());
    }

    // ========================================
    // Constructor Invocation Tests
    // ========================================

    @Test
    public void test_evaluate_constructorInvocation() {
        final Map<String, Object> params = new HashMap<>();

        // Create new objects via OGNL
        Object result = ognlEngine.evaluate("new java.util.ArrayList()", params);
        assertNotNull(result);
        assertTrue(result instanceof java.util.ArrayList);

        // Create with arguments
        Object hashMap = ognlEngine.evaluate("new java.util.HashMap()", params);
        assertNotNull(hashMap);
        assertTrue(hashMap instanceof java.util.HashMap);

        // StringBuilder
        Object sb = ognlEngine.evaluate("new java.lang.StringBuilder('hello')", params);
        assertNotNull(sb);
        assertEquals("hello", sb.toString());
    }

    // ========================================
    // Static Field Access Tests
    // ========================================

    @Test
    public void test_evaluate_staticFieldAccess() {
        final Map<String, Object> params = new HashMap<>();

        // Access static fields
        assertEquals(Integer.MAX_VALUE, ognlEngine.evaluate("@Integer@MAX_VALUE", params));
        assertEquals(Integer.MIN_VALUE, ognlEngine.evaluate("@Integer@MIN_VALUE", params));
        assertEquals(Boolean.TRUE, ognlEngine.evaluate("@Boolean@TRUE", params));
        assertEquals(Boolean.FALSE, ognlEngine.evaluate("@Boolean@FALSE", params));
    }

    @Test
    public void test_evaluate_staticMethodCalls() {
        final Map<String, Object> params = new HashMap<>();

        // Static method calls
        assertEquals("123", ognlEngine.evaluate("@String@valueOf(123)", params));
        assertEquals(42, ognlEngine.evaluate("@Integer@parseInt('42')", params));
        assertEquals("HELLO", ognlEngine.evaluate("@String@valueOf('hello').toUpperCase()", params));
    }

    // ========================================
    // Chained Method Calls Tests
    // ========================================

    @Test
    public void test_evaluate_chainedMethodCalls() {
        final Map<String, Object> params = new HashMap<>();
        params.put("text", "  Hello World  ");

        // Method chaining
        assertEquals("hello world", ognlEngine.evaluate("text.trim().toLowerCase()", params));
        assertEquals("HELLO WORLD", ognlEngine.evaluate("text.trim().toUpperCase()", params));
        assertEquals("Hi World", ognlEngine.evaluate("text.trim().replace('Hello', 'Hi')", params));

        // Chain with substring
        assertEquals("Hello", ognlEngine.evaluate("text.trim().substring(0, 5)", params));
        assertEquals(5, ognlEngine.evaluate("text.trim().substring(0, 5).length()", params));
    }

    // ========================================
    // Type Conversion Tests
    // ========================================

    @Test
    public void test_evaluate_typeConversion() {
        final Map<String, Object> params = new HashMap<>();
        params.put("intVal", 42);
        params.put("strNum", "123");
        params.put("doubleVal", 3.14);

        // Integer to string via method
        assertEquals("42", ognlEngine.evaluate("@String@valueOf(intVal)", params));

        // String to integer via static method
        assertEquals(123, ognlEngine.evaluate("@Integer@parseInt(strNum)", params));

        // Double to int
        assertEquals(3, ognlEngine.evaluate("doubleVal.intValue()", params));

        // Integer arithmetic with mixed types
        Object result = ognlEngine.evaluate("intVal + doubleVal", params);
        assertNotNull(result);
        assertEquals(45.14, ((Number) result).doubleValue(), 0.001);
    }

    // ========================================
    // OGNL Context Variable Tests (#variable)
    // ========================================

    @Test
    public void test_evaluate_contextVariables() {
        final Map<String, Object> params = new HashMap<>();
        List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);
        params.put("numbers", numbers);

        // #this in projection
        Object result = ognlEngine.evaluate("numbers.{#this * 2}", params);
        assertNotNull(result);
        assertTrue(result instanceof List);
        List<?> doubled = (List<?>) result;
        assertEquals(5, doubled.size());
        assertEquals(2, doubled.get(0));
        assertEquals(4, doubled.get(1));
        assertEquals(6, doubled.get(2));
        assertEquals(8, doubled.get(3));
        assertEquals(10, doubled.get(4));

        // #this in selection
        Object filtered = ognlEngine.evaluate("numbers.{? #this > 3}", params);
        assertNotNull(filtered);
        assertTrue(filtered instanceof List);
        List<?> filteredList = (List<?>) filtered;
        assertEquals(2, filteredList.size());
        assertEquals(4, filteredList.get(0));
        assertEquals(5, filteredList.get(1));
    }

    // ========================================
    // Comma (Sequence) Expression Tests
    // ========================================

    @Test
    public void test_evaluate_commaExpression() {
        final Map<String, Object> params = new HashMap<>();

        // Comma expression returns the last value
        Object result = ognlEngine.evaluate("1, 2, 3", params);
        assertEquals(3, result);

        // Comma with string operations
        Object strResult = ognlEngine.evaluate("'hello', 'world'", params);
        assertEquals("world", strResult);
    }

    // ========================================
    // In Operator Tests
    // ========================================

    @Test
    public void test_evaluate_inOperator() {
        final Map<String, Object> params = new HashMap<>();
        params.put("value", 3);

        // in operator
        assertEquals(true, ognlEngine.evaluate("value in {1, 2, 3, 4, 5}", params));
        assertEquals(false, ognlEngine.evaluate("value in {1, 2, 4, 5}", params));

        // not in operator
        assertEquals(true, ognlEngine.evaluate("value not in {1, 2, 4, 5}", params));
        assertEquals(false, ognlEngine.evaluate("value not in {1, 2, 3, 4, 5}", params));
    }

    // ========================================
    // Assignment Expression Tests
    // ========================================

    @Test
    public void test_evaluate_assignmentExpression() {
        final Map<String, Object> params = new HashMap<>();
        TestPerson person = new TestPerson("Alice", 25);
        params.put("person", person);

        // Modify property via OGNL
        ognlEngine.evaluate("person.name = 'Bob'", params);
        assertEquals("Bob", person.getName());

        ognlEngine.evaluate("person.age = 30", params);
        assertEquals(30, person.getAge());
    }

    // ========================================
    // List and Map Literal Tests
    // ========================================

    @Test
    public void test_evaluate_listLiteral() {
        final Map<String, Object> params = new HashMap<>();

        // OGNL list literal
        Object result = ognlEngine.evaluate("{1, 2, 3}", params);
        assertNotNull(result);
        assertTrue(result instanceof List);
        List<?> list = (List<?>) result;
        assertEquals(3, list.size());
        assertEquals(1, list.get(0));
        assertEquals(2, list.get(1));
        assertEquals(3, list.get(2));

        // String list literal (OGNL treats single-quoted chars as Character)
        Object strList = ognlEngine.evaluate("{'a', 'b', 'c'}", params);
        assertNotNull(strList);
        assertTrue(strList instanceof List);
        List<?> strings = (List<?>) strList;
        assertEquals(3, strings.size());
        assertEquals('a', strings.get(0));
    }

    @Test
    public void test_evaluate_mapLiteral() {
        final Map<String, Object> params = new HashMap<>();

        // OGNL map literal
        Object result = ognlEngine.evaluate("#{'key1': 'val1', 'key2': 'val2'}", params);
        assertNotNull(result);
        assertTrue(result instanceof Map);
        Map<?, ?> map = (Map<?, ?>) result;
        assertEquals(2, map.size());
        assertEquals("val1", map.get("key1"));
        assertEquals("val2", map.get("key2"));
    }

    // ========================================
    // Null Handling Tests
    // ========================================

    @Test
    public void test_evaluate_nullValueHandling() {
        final Map<String, Object> params = new HashMap<>();
        params.put("nullVal", null);
        params.put("nonNull", "hello");

        // Null check
        assertEquals(true, ognlEngine.evaluate("nullVal == null", params));
        assertEquals(false, ognlEngine.evaluate("nonNull == null", params));
        assertEquals(true, ognlEngine.evaluate("nonNull != null", params));

        // Ternary with null check
        assertEquals("default", ognlEngine.evaluate("nullVal == null ? 'default' : nullVal", params));
        assertEquals("hello", ognlEngine.evaluate("nonNull == null ? 'default' : nonNull", params));
    }

    @Test
    public void test_evaluate_nullPropertyAccess() {
        final Map<String, Object> params = new HashMap<>();
        TestPerson person = new TestPerson("Alice", 25);
        // address is null
        params.put("person", person);

        // Accessing property of null should return null (error handled)
        assertNull(ognlEngine.evaluate("person.address.city", params));
    }

    // pom.xml pins ognl.version to 3.4.7 deliberately: OGNL 3.4.9+ removed the null-chain
    // short-circuit in property access, so evaluating "a.b.c" when "a.b" is null THROWS on
    // 3.4.9+ instead of returning null as it does on 3.4.7. Fess data store expressions
    // routinely read fields that may be absent on a given document, producing exactly this
    // pattern of null intermediate values (see "Why OGNL 3.4.7" in README.md).
    //
    // OgnlEngine.evaluate() swallows every failure and returns null, so a test written
    // against evaluate() (like test_evaluate_nullPropertyAccess above) cannot tell a
    // 3.4.7-style null short-circuit apart from a 3.4.9+-style thrown exception - both come
    // back as null. This test calls ognl.Ognl directly, bypassing evaluate()'s null-swallowing,
    // so it fails loudly if this plugin is ever built against ognl 3.4.9 or later.
    //
    // Do not delete this test to make a version bump pass; if it fails after bumping
    // ognl.version, that failure is the point - it means the null-chain regression this pin
    // exists to avoid is back.
    @Test
    public void test_ognl347Pin_nullPropertyChainDoesNotThrow() throws Exception {
        final Map<String, Object> a = new HashMap<>();
        a.put("b", null); // "a.b" is present as a key but its value is null.
        final Map<String, Object> root = new HashMap<>();
        root.put("a", a);

        final Object node = ognl.Ognl.parseExpression("a.b.c");
        final Object value = ognl.Ognl.getValue(node, root);

        assertNull(value);
    }

    // ========================================
    // Large/Edge Case Expression Tests
    // ========================================

    @Test
    public void test_evaluate_deeplyNestedExpressions() {
        final Map<String, Object> params = new HashMap<>();
        params.put("x", 10);

        // Deeply nested parentheses
        assertEquals(10, ognlEngine.evaluate("((((x))))", params));

        // Deeply nested ternary
        assertEquals("ten", ognlEngine.evaluate("x == 1 ? 'one' : (x == 5 ? 'five' : (x == 10 ? 'ten' : 'other'))", params));
    }

    @Test
    public void test_evaluate_largeCollectionProjection() {
        final Map<String, Object> params = new HashMap<>();
        List<Integer> numbers = new java.util.ArrayList<>();
        for (int i = 0; i < 100; i++) {
            numbers.add(i);
        }
        params.put("numbers", numbers);

        // Projection on a larger collection
        Object result = ognlEngine.evaluate("numbers.{? #this >= 90}", params);
        assertNotNull(result);
        assertTrue(result instanceof List);
        List<?> filtered = (List<?>) result;
        assertEquals(10, filtered.size());
        assertEquals(90, filtered.get(0));
        assertEquals(99, filtered.get(9));
    }

    @Test
    public void test_evaluate_combinedProjectionAndSelection() {
        final Map<String, Object> params = new HashMap<>();
        List<TestPerson> people = Arrays.asList(new TestPerson("Alice", 20), new TestPerson("Bob", 30), new TestPerson("Charlie", 40),
                new TestPerson("Diana", 25));
        params.put("people", people);

        // Select people over 25, then project their names
        Object result = ognlEngine.evaluate("people.{? #this.age > 25}.{name}", params);
        assertNotNull(result);
        assertTrue(result instanceof List);
        List<?> names = (List<?>) result;
        assertEquals(2, names.size());
        assertEquals("Bob", names.get(0));
        assertEquals("Charlie", names.get(1));
    }

    // ========================================
    // Bitwise Operations Tests
    // ========================================

    @Test
    public void test_evaluate_bitwiseOperations() {
        final Map<String, Object> params = new HashMap<>();
        params.put("a", 0b1010); // 10
        params.put("b", 0b1100); // 12

        // Bitwise AND
        assertEquals(0b1000, ognlEngine.evaluate("a & b", params)); // 8

        // Bitwise OR
        assertEquals(0b1110, ognlEngine.evaluate("a | b", params)); // 14

        // Bitwise XOR
        assertEquals(0b0110, ognlEngine.evaluate("a ^ b", params)); // 6

        // Bit shift
        assertEquals(20, ognlEngine.evaluate("a << 1", params));
        assertEquals(5, ognlEngine.evaluate("a >> 1", params));
    }

    // ========================================
    // getName() Test
    // ========================================

    @Test
    public void test_getName() {
        assertEquals("ognl", ognlEngine.getName());
    }

    // ========================================
    // Helper Classes for Testing
    // ========================================

    public static class TestPerson {
        private String name;
        private int age;
        private TestAddress address;

        public TestPerson(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }

        public TestAddress getAddress() {
            return address;
        }

        public void setAddress(TestAddress address) {
            this.address = address;
        }

        public String getInfo() {
            return name + " (" + age + ")";
        }
    }

    public static class TestAddress {
        private String city;
        private String country;

        public TestAddress(String city, String country) {
            this.city = city;
            this.country = country;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }
    }

    @Test
    public void test_evaluate_contextVariableSyntax() {
        final Map<String, Object> params = new HashMap<>();
        params.put("value", "Hello");
        params.put("count", 3);

        // Root access (the historical behaviour) keeps working.
        assertEquals("Hello", ognlEngine.evaluate("value", params));
        assertEquals("HELLO", ognlEngine.evaluate("value.toUpperCase()", params));

        // The #var syntax that OGNL users expect now resolves to the same values.
        assertEquals("Hello", ognlEngine.evaluate("#value", params));
        assertEquals(5, ognlEngine.evaluate("#value.length()", params));
        assertEquals("Hello3", ognlEngine.evaluate("#value + #count", params));

        // #root stays available.
        assertEquals("Hello", ognlEngine.evaluate("#root.value", params));

        // Unknown names still evaluate to null rather than throwing.
        assertNull(ognlEngine.evaluate("#nosuch", params));
    }

    // ========================================
    // DI Registration Tests
    // ========================================

    @Test
    public void test_registerAndLookupByName() {
        ognlEngine.register();

        final ScriptEngine engine = ComponentUtil.getScriptEngineFactory().getScriptEngine("ognl");
        assertNotNull(engine);

        final Map<String, Object> params = new HashMap<>();
        params.put("name", "world");
        assertEquals("hi world", engine.evaluate("'hi ' + name", params));

        assertNotNull(ComponentUtil.getScriptEngineFactory().getScriptEngine("ognlengine"));
    }

    @Test
    public void test_diContainerRegistersOgnlEngineViaXmlPostConstruct() {
        // The container loads fess_se++.xml which declares ognlEngine with postConstruct="register".
        // This test verifies that the XML properly instantiates and registers the engine.
        final ScriptEngine engine = ComponentUtil.getScriptEngineFactory().getScriptEngine("ognl");
        assertNotNull("Engine should be registered by fess_se++.xml postConstruct", engine);

        final Map<String, Object> params = new HashMap<>();
        params.put("name", "world");
        assertEquals("Engine from XML should evaluate expressions", "hi world", engine.evaluate("'hi ' + name", params));

        assertNotNull("Engine should also be registered by lowercased class name",
                ComponentUtil.getScriptEngineFactory().getScriptEngine("ognlengine"));
    }

    @Test
    public void test_abbreviateScript() {
        ognlEngine.setMaxScriptLogLength(10);
        assertEquals("-", ognlEngine.abbreviateScript(null));
        assertEquals("123456789", ognlEngine.abbreviateScript("123456789"));
        assertEquals("1234567890", ognlEngine.abbreviateScript("1234567890"));
        assertEquals("1234567...", ognlEngine.abbreviateScript("12345678901"));
    }

    // ========================================
    // Expression Cache Tests
    // ========================================

    @Test
    public void test_expressionCache_reusesParsedTree() {
        ognlEngine.setExpressionCacheSize(2);
        ognlEngine.init();

        final Map<String, Object> params = new HashMap<>();
        params.put("a", 1);
        params.put("b", 2);

        assertEquals(1, ognlEngine.evaluate("a", params));
        assertEquals(1, ognlEngine.evaluate("a", params));
        assertEquals(1L, ognlEngine.getExpressionCache().size());

        assertEquals(2, ognlEngine.evaluate("b", params));
        assertEquals(2L, ognlEngine.getExpressionCache().size());

        assertEquals(3, ognlEngine.evaluate("a + b", params));
        assertEquals(2L, ognlEngine.getExpressionCache().size());
    }

    @Test
    public void test_expressionCache_concurrentEvaluation() throws Exception {
        ognlEngine.init();
        final int threads = 8;
        final int taskCount = threads * 50;
        final java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(threads);
        try {
            // Every task shares the same expression text so the cache genuinely serves one
            // shared parse tree, but each task binds a distinct "value" and asserts a
            // task-specific expected result: a cross-thread bleed of evaluation state would
            // then surface as a wrong value, not just a thrown exception.
            final java.util.List<java.util.concurrent.Future<Object>> futures = new java.util.ArrayList<>();
            for (int i = 0; i < taskCount; i++) {
                final int taskIndex = i;
                futures.add(pool.submit(() -> {
                    final Map<String, Object> params = new HashMap<>();
                    params.put("value", "task" + taskIndex);
                    return ognlEngine.evaluate("value.toUpperCase() + value.length()", params);
                }));
            }
            for (int i = 0; i < taskCount; i++) {
                final String value = "task" + i;
                final String expected = value.toUpperCase() + value.length();
                assertEquals(expected, futures.get(i).get(10, java.util.concurrent.TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void test_auditLog_oncePerExpression() {
        final java.util.List<String> logs = new java.util.ArrayList<>();
        final OgnlEngine engine = new OgnlEngine() {
            @Override
            protected void logScriptExecution(final String script, final String result) {
                logs.add(script + "|" + result);
            }
        };
        engine.init();

        final Map<String, Object> params = new HashMap<>();
        params.put("value", "a");

        engine.evaluate("value", params);
        engine.evaluate("value", params);
        engine.evaluate("value", params);
        assertEquals(1, logs.size());
        assertEquals("value|success", logs.get(0));

        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> engine.evaluate("1 / 0", params));
        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> engine.evaluate("1 / 0", params));
        assertEquals(2, logs.size());
        assertEquals("1 / 0|failure:ArithmeticException", logs.get(1));
    }

    @Test
    public void test_evaluateFailureLog_omitsParameterValues() {
        // OgnlEngine logs safeParamMap.keySet() - not the map itself - on evaluation failure,
        // specifically so that parameter VALUES (crawled document bodies, potentially
        // credentials) never reach the log; only the key names do. This attaches a real log4j2
        // appender directly to OgnlEngine's logger and asserts the captured message contains
        // the parameter key but not its value, so that a change back to logging safeParamMap
        // itself - e.g. "to see what's happening" while debugging a mapping problem - fails
        // this test instead of only showing up as a leak in a production log file.
        final java.util.List<String> messages = new java.util.ArrayList<>();
        final org.apache.logging.log4j.core.appender.AbstractAppender appender =
                new org.apache.logging.log4j.core.appender.AbstractAppender("ognlEngineTestAppender", null, null, false,
                        org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
                    @Override
                    public void append(final org.apache.logging.log4j.core.LogEvent event) {
                        messages.add(event.getMessage().getFormattedMessage());
                    }
                };
        appender.start();

        final org.apache.logging.log4j.core.Logger coreLogger =
                (org.apache.logging.log4j.core.Logger) org.apache.logging.log4j.LogManager.getLogger(OgnlEngine.class);
        final org.apache.logging.log4j.Level originalLevel = coreLogger.getLevel();
        coreLogger.addAppender(appender);
        coreLogger.setLevel(org.apache.logging.log4j.Level.WARN);

        try {
            final Map<String, Object> params = new HashMap<>();
            params.put("secretParam", "TOP-SECRET-VALUE-12345");

            org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> ognlEngine.evaluate("1 / 0", params));

            assertEquals(1, messages.size());
            final String message = messages.get(0);
            assertTrue("failure log must mention the parameter key", message.contains("secretParam"));
            assertFalse("failure log must not leak the parameter value", message.contains("TOP-SECRET-VALUE-12345"));
        } finally {
            coreLogger.removeAppender(appender);
            coreLogger.setLevel(originalLevel);
            appender.stop();
        }
    }

    /** Collects the WARN messages OgnlEngine emits while {@code body} runs. */
    private List<String> captureWarnings(final Runnable body) {
        final java.util.List<String> messages = new java.util.ArrayList<>();
        final org.apache.logging.log4j.core.appender.AbstractAppender appender =
                new org.apache.logging.log4j.core.appender.AbstractAppender("ognlEngineJobNameAppender", null, null, false,
                        org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
                    @Override
                    public void append(final org.apache.logging.log4j.core.LogEvent event) {
                        messages.add(event.getMessage().getFormattedMessage());
                    }
                };
        appender.start();
        final org.apache.logging.log4j.core.Logger coreLogger =
                (org.apache.logging.log4j.core.Logger) org.apache.logging.log4j.LogManager.getLogger(OgnlEngine.class);
        final org.apache.logging.log4j.Level originalLevel = coreLogger.getLevel();
        coreLogger.addAppender(appender);
        coreLogger.setLevel(org.apache.logging.log4j.Level.WARN);
        try {
            body.run();
        } finally {
            coreLogger.removeAppender(appender);
            coreLogger.setLevel(originalLevel);
            appender.stop();
        }
        return messages;
    }

    @Test
    public void test_evaluate_failureWarnsWithTheJobName() {
        // The warning carries the expression, which on its own does not say which job produced
        // it, so the job is named as well.
        final org.codelibs.fess.opensearch.config.exentity.ScheduledJob scheduledJob =
                new org.codelibs.fess.opensearch.config.exentity.ScheduledJob();
        scheduledJob.setId("J1");
        scheduledJob.setName("Migrated Crawler");
        final OgnlEngine engine = new OgnlEngine() {
            @Override
            protected org.codelibs.fess.opensearch.config.exentity.ScheduledJob getCurrentScheduledJob() {
                return scheduledJob;
            }
        };
        final List<String> messages = captureWarnings(() -> org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class,
                () -> engine.evaluate("1 / 0", new HashMap<>())));
        assertTrue("the warning must name the job whose script failed: " + messages,
                messages.stream().anyMatch(m -> m.contains("job=Migrated Crawler(id=J1)")));
    }

    @Test
    public void test_evaluate_failureWarnsWithoutAJob() {
        // Document boosts, crawler field scripts and path mappings run outside the scheduler.
        final List<String> messages = captureWarnings(() -> org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class,
                () -> ognlEngine.evaluate("1 / 0", new HashMap<>())));
        assertTrue("an evaluation outside a scheduled job must say so: " + messages,
                messages.stream().anyMatch(m -> m.contains("job=none")));
    }

    @Test
    public void test_evaluate_expressionMaxLengthWarnsWithTheJobName() {
        // An over-long expression is rejected before it is ever parsed. It is still a refusal to
        // evaluate, so it is reported like any other, and the warning names the job.
        final org.codelibs.fess.opensearch.config.exentity.ScheduledJob scheduledJob =
                new org.codelibs.fess.opensearch.config.exentity.ScheduledJob();
        scheduledJob.setId("J2");
        scheduledJob.setName("Long Expression Job");
        final OgnlEngine engine = new OgnlEngine() {
            @Override
            protected org.codelibs.fess.opensearch.config.exentity.ScheduledJob getCurrentScheduledJob() {
                return scheduledJob;
            }
        };
        engine.setExpressionMaxLength(20);
        final List<String> messages = captureWarnings(() -> org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class,
                () -> engine.evaluate("'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa'", new HashMap<>())));
        assertTrue("the length warning must name the job as well: " + messages,
                messages.stream().anyMatch(m -> m.contains("job=Long Expression Job(id=J2)")));
    }

    @Test
    public void test_evaluate_interruptionIsNotReportedAsAFailedScript() {
        // Stopping a running job interrupts its thread; the scheduler reports that itself.
        try {
            final List<String> messages = captureWarnings(() -> {
                final ScriptEngineException e = org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> ognlEngine
                        .evaluate("@java.lang.Thread@currentThread().interrupt(), @java.lang.Thread@sleep(1000L)", new HashMap<>()));
                // the scheduler tells a stopped job from a failed one by the causes
                assertTrue("the interruption must stay in the causes: " + e,
                        ExceptionUtils.indexOfType(e, InterruptedException.class) >= 0);
            });
            assertTrue("stopping a job must not warn about its script: " + messages, messages.isEmpty());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    public void test_evaluate_wrappedInterruptionIsNotReportedAsAFailedScript() {
        // Blocking calls often hand an interruption on as the cause of an unchecked exception.
        final Map<String, Object> params = new HashMap<>();
        params.put("task", new InterruptedTask());
        final List<String> messages = captureWarnings(() -> {
            final ScriptEngineException e = org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class,
                    () -> ognlEngine.evaluate("task.run()", params));
            assertTrue("the interruption must stay in the causes: " + e, ExceptionUtils.indexOfType(e, InterruptedException.class) >= 0);
        });
        assertTrue("stopping a job must not warn about its script: " + messages, messages.isEmpty());
    }

    public static class InterruptedTask {
        public void run() {
            throw new IllegalStateException("wrapper", new InterruptedException());
        }
    }

    @Test
    public void test_isExpressionCompilerAvailable() {
        // javassist reaches Fess through org.lastaflute:lasta-di and is required by ognl.
        assertTrue("javassist must be on the classpath", OgnlEngine.isExpressionCompilerAvailable());
    }

    @Test
    public void test_evaluate_expressionMaxLength() {
        ognlEngine.setExpressionMaxLength(20);
        final Map<String, Object> params = new HashMap<>();
        params.put("value", "x");

        assertEquals("x", ognlEngine.evaluate("value", params));

        final StringBuilder buf = new StringBuilder("value");
        while (buf.length() <= 20) {
            buf.append(" + value");
        }
        final String tooLong = buf.toString();
        org.junit.jupiter.api.Assertions.assertThrows(ScriptEngineException.class, () -> ognlEngine.evaluate(tooLong, params));
    }
}
