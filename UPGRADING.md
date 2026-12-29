# Upgrading

## 15.11 (from 15.8, 15.9 or 15.10)

The plugin now uses OGNL 3.4.19 instead of 3.4.7. No setting changes. Properties of missing
(`null`) values are still `null`, and reading a property still ignores the case of its name (for
example `file.owned_by.id` for a `getID()` method).

A map that has a `size`, `keys`, `keySet`, `values` or `isEmpty` key now returns its value. Before,
these names described the map, so `content_length=file.size` indexed the number of entries of
`file` instead of the size of the file. Re-crawl data stores that use such an expression with the
script type `ognl`. To ask for the number of entries, write `file.size()`.

Change an expression only if it does one of the following.

| The expression | Since 15.11 | Write instead |
| --- | --- | --- |
| Calls any method of a `Method`, `Field` or `Constructor` object, such as `x.getClass().getMethod("length", null).invoke(x, null)` or `.getName()` on one | Fails: OGNL rejects these calls (CVE-2026-113730) | Call the method or read the property directly |
| Assigns a property in a different case than its setter, such as `x.url = "..."` for `setURL` | Fails | The exact name: `x.URL = "..."` |
| Assigns to a method name instead of a property, such as `x.append = "a"` or `x.setName = "a"` | Fails: assigning reaches only setters and fields | Call the method (`x.append("a")`) or assign the property (`x.name = "a"`) |
| Has a number without a leading zero right after `?`, such as `flag ?.5 : .1` | Syntax error, because `?.` is now the safe navigation operator | `flag ? 0.5 : 0.1` |
| Evaluates a string as an expression over a missing value, such as `"a.b"(#root)` | Fails when `a` is `null` | `a.b` |
| Has a `BigDecimal` literal with an enormous exponent, such as `1e999999999B` | Syntax error | A literal within range |
