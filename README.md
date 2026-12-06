# TDscript

## Creators

- Jasper S. Espartero (jasper-espartero-upv)
- Carlo Joshua E. De Lemos (cjdelemos)

## Overview

**TDscript** is a domain-specific programming language (DSL) designed to be as readable as possible even for non-programmers, as long as they are familiar with the basic concepts of tower defense games. The terminology used in the language is based on common tower defense elements such as towers, enemies, waves, upgrades, and abilities, allowing users to configure and implement tower-defense game behavior using familiar concepts.

## Host language and build

- Host language: Kotlin 2.0.20
- Version metadata: build.gradle.kts
- Build: `./build.sh`
- JDK version: 21

## Running it

| Command                   | What it does |
|---------------------------|--------------|
| `./run <file>`            | Runs a program. Only `print` statements produce output. |
| `./run --tokenize <file>` | Prints the token stream. |
| `./run --parse <file>`    | Prints the parsed tree of each expression statement. |
| `./run --eval <file>`     | Runs the program like `./run <file>`, and also prints the value of each expression statement. |
| `./run`                   | Starts the REPL. A block can be typed over several lines; the `.` prompt means a block is still open. |

## Grammar

The order of precedence is as shown, from loosest to tightest:

```text
program        -> NEWLINE* ( declaration NEWLINE* )* EOF

declaration    -> varDecl
                | funDecl
                | entityDecl
                | statement

entityDecl     -> ( "tower" | "wave" | "enemy" | "upgrade"
                  | "ability" | "projectile" | "map" ) IDENTIFIER block

varDecl        -> "var" IDENTIFIER ( "=" expression )? statementEnd

funDecl        -> "function" IDENTIFIER "(" parameters? ")" block
parameters     -> IDENTIFIER ( "," IDENTIFIER )*

statement      -> printStmt
                | exprStmt
                | ifStmt
                | whileStmt
                | forStmt
                | returnStmt
                | block

printStmt      -> "print" expression statementEnd
exprStmt       -> expression statementEnd
ifStmt         -> "if" "(" expression ")" statement ( "else" statement )?
whileStmt      -> "while" "(" expression ")" statement
forStmt        -> "for" "(" ( varDecl | exprStmt )? ","? expression? ","? expression? ")" statement
returnStmt     -> "return" expression?
block          -> "{" NEWLINE* ( declaration NEWLINE* )* "}" statementEnd
statementEnd   -> NEWLINE | EOF | (before) "}"

expression     -> assignment
assignment     -> IDENTIFIER "=" assignment | equality
equality       -> comparison ( ("!=" | "==") comparison )*
comparison     -> term ( (">" | ">=" | "<" | "<=") term )*
term           -> factor ( ("+" | "-") factor )*
factor         -> unary ( ("*" | "/") unary )*
unary          -> ("!" | "-") unary | primary
primary        -> NUMBER | STRING | IDENTIFIER | "null" | "true" | "false" | "(" expression ")"
```

Exit codes: 0 for successful execution, 65 for lexical or syntax errors, and 70 for runtime errors.

## Parse Output Format

The `--parse` flag prints expressions using parenthesized prefix notation.

Example:

```text
(+ 1.0 (* 2.0 3.0))
```

## File extension

`.tds`

## Lexical structure

### Keywords

| Keyword      | Purpose                                                                  |
|--------------|--------------------------------------------------------------------------|
| `var`        | Declares a variable.                                                     |
| `if`         | Executes a block when a condition is true.                               |
| `else`       | Executes a block when the preceding `if` condition is false.             |
| `while`      | Repeatedly executes a block while a condition is true.                   |
| `for`        | Repeatedly executes a block according to a loop condition or iteration.  |
| `function`   | Declares a user-defined function.                                        |
| `return`     | Ends the execution of a function and optionally provides a return value. |
| `true`       | Represents the boolean value `true`.                                     |
| `false`      | Represents the boolean value `false`.                                    |
| `null`       | Represents the null value.                                               |
| `tower`      | Defines a tower.                                                         |
| `wave`       | Defines a wave.                                                          |
| `enemy`      | Defines an enemy.                                                        |
| `upgrade`    | Defines an upgrade.                                                      |
| `ability`    | Defines an ability.                                                      |
| `projectile` | Defines a projectile.                                                    |
| `map`        | Defines a map.                                                           |

### Operators

| Operator | Category | Operands | Associativity | Precedence |
|---|---|---|---|---|
| `=` | assignment | binary | right | 1 |
| `==` | comparison | binary | left | 2 |
| `!=` | comparison | binary | left | 2 |
| `<` | comparison | binary | left | 3 |
| `>` | comparison | binary | left | 3 |
| `<=` | comparison | binary | left | 3 |
| `>=` | comparison | binary | left | 3 |
| `+` | arithmetic / concatenation | binary | left | 4 |
| `-` | arithmetic | binary | left | 4 |
| `*` | arithmetic | binary | left | 5 |
| `/` | arithmetic | binary | left | 5 |
| `!` | logical | unary | right | 6 |
| `-` | arithmetic | unary | right | 6 |

### Literals

| Kind    | Syntax            | Produces      |
|---------|-------------------|---------------|
| Number  | `42`, `3.14`      | Numeric value |
| String  | `"Hello, World!"` | String value  |
| Boolean | `true`, `false`   | Boolean value |
| Null    | 'null'            | Null Value    |

Numbers are scanned as `Double` values. A decimal point is treated as part of a number only when it is followed by a digit.

Strings may span multiple lines. The scanner reports an error when a string reaches the end of the source without a closing quotation mark.

### Identifiers

- Start characters: Letters (`A-Z`, `a-z`) or `_`
- Continue characters: Letters (`A-Z`, `a-z`), numbers (`0-9`), or `_`
- Case-sensitive: Yes
- Keywords are recognized when their complete text matches a reserved keyword.
- Identifiers may contain underscores and numbers after the first character.

### Comments

- Line comments: `//`
- Block comments: `/* ... */`
- Nesting: Not supported
- Both line and block comments are ignored by the scanner.
- Unterminated block comments produce a lexical error.

## Whitespace and termination

- Spaces, carriage returns (\r), and tabs (\t) are ignored as whitespace.
- Newlines (\n) produce `NEWLINE` tokens and increment the line number. A newline inside a block comment or a string does not produce a token.
- Statement terminator: a statement ends at a newline, at the end of the file, or right before the `}` that closes its block, so `{ print 1 }` is valid on one line. Semicolons are not used.
- A line break always ends a statement, so an expression cannot continue onto the next line.
- Blank lines and comment-only lines between statements are ignored.

TDscript uses the `print` statement to evaluate an expression and display its result.

Example:

```text
print 2 + 3
print "Hello, TDscript!"
```

Output:

```text
5
Hello, TDscript!
```
- Block delimiters: `{` and `}`
- Grouping delimiters: `(` and `)`

The scanner recognizes the following punctuation:

- `:`
- `,`
- `.`

## Token output format

```
Token(type=IDENTIFIER, lexeme=hello, literal=null, line=1)
```
- type=IDENTIFIER: The category/enum classification assigned by the scanner (identifies hello as a variable or function name, not a keyword).

- lexeme=hello: The exact slice of raw source code text read by the scanner.

- literal=null: The literal value associated with the token, if applicable. Non-literal tokens use `null`.

- line=1: The 1-based line number in the source file where this token was encountered.

A `NEWLINE` token prints its lexeme as `\n`, so every token stays on one line:

```
Token(type=NEWLINE, lexeme=\n, literal=null, line=1)
```

## Evaluation Semantics

### Runtime Values

TDscript represents runtime values using Kotlin's `Any?` type. Numbers are represented as `Double`, strings as `String`, booleans as `Boolean`, and the null value as `null`.

The evaluator checks operand types at runtime to ensure that operations follow TDscript's evaluation rules. Operations involving unsupported operand types produce runtime errors.

### Value Printing

- **Numbers:** Printed without a trailing `.0` when the fractional part is zero; otherwise, printed using a consistent decimal representation.
- **Strings:** Printed without quotation marks.
- **Booleans:** Printed as `true` or `false`.
- **Null:** Printed as `null`.

These formatting rules apply consistently to evaluated values and string conversion.

### Conditions and Truthiness

TDscript uses strict boolean evaluation. Conditions in `if`, `while`, and other conditional contexts must evaluate to a boolean. Values of other types produce a runtime error.

The `!` operator also accepts boolean operands only. Applying logical negation to a non-boolean value produces a runtime error.

### Addition and String Concatenation

- Adding two numbers performs numeric addition.
- If either operand is a string, both operands are converted to their string representations and concatenated.
- If neither operand is a string, both operands must be numbers. Otherwise, evaluation produces a runtime error.

String conversion follows TDscript's value-printing rules.

### Equality

Values of the same type are compared by value. Values of different types are considered unequal, and two null values compare equal.

The `!=` operator returns the inverse of `==`.

### Evaluation Order

Binary expressions evaluate their left operand before their right operand. The operator is applied after both operands have been evaluated.

### Invalid Operations and Runtime Errors

Arithmetic and comparison operations require operands of the appropriate types. Negating a non-number, applying logical negation to a non-boolean, or performing another unsupported operation produces a runtime error.

Runtime errors include a source line number and are reported to standard error. In file mode, a runtime error terminates evaluation with exit code `70`. In the REPL, the error is reported and the prompt remains available for further input.

### Scope and bindings

- **Paradigm:** TDscript follows an imperative programming paradigm.
- **Mutability:** Variables are mutable. Their values can be changed through assignment.
- **Scope:** TDscript uses block scope with static (lexical) scope lookup. A variable declared inside a block belongs to that block. A nested block can access variables declared in its enclosing scopes, but an enclosing scope cannot access variables declared only inside a nested block.
- **Binding time:** Variable bindings are established at runtime, when the variable declaration is executed.
- **Storage lifetime:** A variable remains available for the lifetime of its scope. When execution leaves that scope, its local bindings are no longer accessible. Variables in the global scope remain available throughout program execution. In the REPL, global bindings persist between input lines.
- **Redeclaration:** Redeclaring a variable in the same scope is allowed and updates its existing value. It does not create a separate binding.
- **Uninitialized variable:** A declaration without an initializer, such as `var x`, creates the variable with the value `null`.
- **Assignment:** An assignment such as `x = 10` updates an existing variable. Assignment does not implicitly declare a new variable.
- **Undefined variable:** Reading or assigning a variable that has not been declared produces a runtime error with exit code `70`.

### Environment and lookup rules

TDscript uses an environment to store variable names and their associated values. Each environment represents a scope and may refer to an enclosing environment.

The environment provides three operations:

- `define(name, value)` creates or updates a binding in the current scope only.
- `get(name)` searches for a variable in the current scope. If it is not found, the search continues through enclosing scopes until the variable is found or no enclosing scope remains.
- `assign(name, value)` searches for an existing variable in the current scope and then enclosing scopes. It updates the first matching binding and does not create a new variable.

**Worked lookup trace**

Consider three nested scopes:

| Scope | Declared variables |
|---|---|
| Outer | `x = 10` |
| Middle | `y = 20` |
| Inner | `z = 30` |

If the program reads `x` while executing inside the Inner scope, lookup proceeds as follows:

1. Check the Inner scope. `x` is not declared there.
2. Check the Middle scope. `x` is not declared there either.
3. Check the Outer scope. `x` is found with the value `10`.
4. Return `10`.

The lookup stops as soon as it finds the variable. If the variable is not found in any enclosing scope, TDscript reports an undefined-variable runtime error.

**Shadowing**

If an Inner scope declares another variable named `x`, that declaration creates or updates the binding in the Inner scope. References to `x` inside that scope resolve to the Inner binding, hiding the Outer binding. The Outer binding remains unchanged and becomes accessible again after leaving the Inner scope.

### Division by Zero

Division by zero produces a runtime error.

## Errors and diagnostics

Lexical errors are printed using the following format:

```text
[line <line>] Error: <message>
```

For example:

```text
[line 1] Error: Unexpected character: @
```

Syntax errors name the token where the error was found:

```text
[line <line>] Error at '<lexeme>': <message>
[line <line>] Error at end of line: <message>
[line <line>] Error at end: <message>
```

Runtime errors are printed as:

```text
[line <line>] RuntimeError: <message>
```

The whole file is scanned and parsed before anything runs. Every lexical and syntax error is reported, and then the program exits with code `65` without running any statement. After a syntax error, the parser skips to the next line, or to the `}` that closes the current block, and continues. A runtime error stops the program with exit code `70`. In the REPL, errors are reported and the REPL keeps running.

| Failure | Exit code |
|---|---|
| [lexical error] | 65 |
| [syntax error] | 65 |
| [runtime error] | 70 |

## Testing conventions


| Folder | Activity | Mode | Flag |
|---|---|---|---|
| tests/lab0 | Setup | sidecar | `--tokenize` |
| tests/lab1 | Scanner | sidecar | `--tokenize` |
| tests/lab2 | Parser | sidecar | `--parse` |
| tests/lab3 | Evaluator | inline | `--eval` |
| tests/lab4 | Context | inline | none |
| tests/lab5 | Functions | inline | none |

- Lab 1 tests verify tokenization and lexical behavior.
- Lab 2 tests verify parsing and operator precedence.
- Lab 3 tests verify expression evaluation and runtime behavior.
- Lab 4 tests verify statements, blocks, scope, shadowing, and error recovery.

Run the implemented lab tests locally with:

```bash
curl -sSL https://raw.githubusercontent.com/WhiteLicorice/cmsc-124-harness/v1.1/run_tests.py -o run_tests.py
./build.sh
python3 run_tests.py tests/lab0
python3 run_tests.py tests/lab1
python3 run_tests.py tests/lab2
python3 run_tests.py tests/lab3
python3 run_tests.py tests/lab4
```

## Design rationale

TDscript uses tower defense terminology as part of its language vocabulary so that its syntax can reflect concepts familiar to its intended users. Keywords such as `tower`, `wave`, `enemy`, `upgrade`, `ability`, `projectile`, and `map` are reserved for this purpose.

The scanner follows a conventional tokenization approach where whitespace is ignored, comments are skipped, and identifiers are checked against the language's reserved keywords.

## Known limitations

- Only variable declarations, `print`, expression statements, and blocks are implemented. Control flow (`if`, `while`, `for`), functions, `return`, and tower-defense entities are in the grammar but planned for later labs.
- `--parse` prints only expression statements; other statements are parsed but not printed.
- A lexical error can cause an extra syntax error on the same line, because the parser never sees the invalid character.
- In the REPL, line numbers in error messages restart at 1 for each input.
- Block comments cannot be nested.

## Changelog

| Activity | What changed in the language                                                                                                                          |
| -------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| Lab 1    | Defined TDscript's lexical structure, including keywords, operators, literals, identifiers, comments, whitespace handling, and token output behavior. Updated lab0 test expected token output files (`*.expected`) to match the exact string format emitted by the Scanner. |
| Lab 2 | Implemented expression parsing, operator precedence, associativity, grouping, variables, and assignment expressions. |
| Lab 3 | Implemented AST expression evaluation, runtime values, strict boolean evaluation, string concatenation, comparisons, equality, runtime errors, `--eval`, and the interactive REPL. |
| Lab 4 | Decided variable scope and binding rules, including block scope, runtime binding, mutable variables, redeclaration behavior, uninitialized variables, undefined-name errors, and the environment operations. Added `print`, expression statements, and `{ }` blocks with nested scope. Newlines now produce `NEWLINE` tokens and end statements (lab0 and lab1 now use `--tokenize`, and lab1's expected output includes `NEWLINE` tokens). `./run <file>` runs a program, while `--eval` also prints expression values. All lexical and syntax errors are reported before exiting with `65`. The REPL accepts multi-line blocks. |