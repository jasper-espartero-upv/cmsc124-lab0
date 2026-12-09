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

### Example program

`examples/wave_simulation.tds` defends a base against five waves of enemies, using the tower defense ideas TDscript is built around. The map is a path the enemies walk. Towers are closures that fire projectiles and remember their own level. Defeated enemies drop gold that buys upgrades between waves, and a once-per-wave Meteor ability stops an enemy at the gate. Recursion grows enemy health and plays each wave in turn. Run it with:

```bash
./run examples/wave_simulation.tds
```

Writing it showed three gaps in the language. There are no lists, so each tower is its own variable. There is no remainder operator, so the program finds remainders with a loop. And the tower defense words are reserved keywords with no grammar yet, so they cannot be used as names either: `upgrade` had to become `upgradeTower`, and `wave` became `waveNumber`.

## Grammar

The grammar goes from a whole program down to the tightest-binding expressions. Within expressions, precedence goes from loosest (`assignment`) to tightest (`primary`).

```text
program        -> NEWLINE* ( declaration NEWLINE* )* EOF

declaration    -> funDecl
                | varDecl
                | statement

funDecl        -> "function" IDENTIFIER "(" parameters? ")" block
parameters     -> IDENTIFIER ( "," IDENTIFIER )*
varDecl        -> "var" IDENTIFIER ( "=" expression )? statementEnd

statement      -> printStmt
                | ifStmt
                | whileStmt
                | forStmt
                | returnStmt
                | block
                | exprStmt

printStmt      -> "print" expression statementEnd
ifStmt         -> "if" "(" expression ")" NEWLINE* statement
                  ( NEWLINE* "else" NEWLINE* statement )?
whileStmt      -> "while" "(" expression ")" NEWLINE* statement
forStmt        -> "for" "(" forInit? "," expression? "," expression? ")"
                  NEWLINE* statement
forInit        -> "var" IDENTIFIER ( "=" expression )?
                | expression
returnStmt     -> "return" expression? statementEnd
block          -> "{" NEWLINE* ( declaration NEWLINE* )* "}" statementEnd
exprStmt       -> expression statementEnd
statementEnd   -> NEWLINE | EOF | (before) "}" | (before) "else"

expression     -> assignment
assignment     -> IDENTIFIER "=" assignment | logicOr
logicOr        -> logicAnd ( "or" logicAnd )*
logicAnd       -> equality ( "and" equality )*
equality       -> comparison ( ( "!=" | "==" ) comparison )*
comparison     -> term ( ( ">" | ">=" | "<" | "<=" ) term )*
term           -> factor ( ( "+" | "-" ) factor )*
factor         -> unary ( ( "*" | "/" ) unary )*
unary          -> ( "!" | "-" ) unary | call
call           -> primary ( "(" arguments? ")" )*
arguments      -> expression ( "," expression )*
primary        -> NUMBER | STRING | IDENTIFIER | "null" | "true" | "false"
                | "(" expression ")"
```

Declarations (`var` and `function`) are allowed at the top level of a program and directly inside a block. They cannot be the body of `if`, `while`, or `for`; put the declaration inside a block instead.

`for` has no evaluator rule of its own: the parser rewrites it into a `while` loop (see *Control Flow*).

The tower-defense keywords (`tower`, `wave`, `enemy`, `upgrade`, `ability`, `projectile`, `map`) are reserved but have no grammar rule yet.

Exit codes: 0 for successful execution, 65 for lexical or syntax errors, and 70 for runtime errors.

## Parse Output Format

The `--parse` flag prints expressions using parenthesized prefix notation.

Example:

```text
(+ 1.0 (* 2.0 3.0))
```

Logical operators print like binary operators, and calls print as `call` followed by the callee and the arguments:

```text
(or (and true false) (call isReady wave))
```

## File extension

`.tds`

## Lexical structure

### Keywords

| Keyword      | Purpose                                                                  |
|--------------|--------------------------------------------------------------------------|
| `var`        | Declares a variable.                                                     |
| `if`         | Runs a statement only when a condition is `true`.                        |
| `else`       | Runs a statement when the preceding `if` condition is `false`.           |
| `while`      | Repeats a statement while a condition is `true`.                         |
| `for`        | Repeats a statement with an initializer, a condition, and an increment.  |
| `function`   | Declares a named function.                                               |
| `return`     | Ends a function call and gives its result; a bare `return` gives `null`. |
| `and`        | Logical AND; evaluates its right side only when the left side is `true`. |
| `or`         | Logical OR; evaluates its right side only when the left side is `false`. |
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
| `or` | logical | binary | left | 2 |
| `and` | logical | binary | left | 3 |
| `==` | comparison | binary | left | 4 |
| `!=` | comparison | binary | left | 4 |
| `<` | comparison | binary | left | 5 |
| `>` | comparison | binary | left | 5 |
| `<=` | comparison | binary | left | 5 |
| `>=` | comparison | binary | left | 5 |
| `+` | arithmetic / concatenation | binary | left | 6 |
| `-` | arithmetic | binary | left | 6 |
| `*` | arithmetic | binary | left | 7 |
| `/` | arithmetic | binary | left | 7 |
| `!` | logical | unary | right | 8 |
| `-` | arithmetic | unary | right | 8 |
| `( )` | call | postfix | left | 9 |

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
- Statement terminator: a statement ends at a newline, at the end of the file, right before the `}` that closes its block, or right before `else`, so `{ print 1 }` and `} else {` are valid on one line. Semicolons are not used.
- A line break always ends a statement, so an expression cannot continue onto the next line.
- Blank lines and comment-only lines between statements are ignored.
- The body of `if`, `else`, `while`, and `for` may start on the same line or on the next line.
- `else` may come right after the `if` branch on the same line, or at the start of the next line.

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

TDscript represents runtime values using Kotlin's `Any?` type. Numbers are represented as `Double`, strings as `String`, booleans as `Boolean`, and the null value as `null`. Functions are values too: user-defined and native functions both implement the `Callable` interface, so they can be stored in variables, passed as arguments, and returned from calls.

The evaluator checks operand types at runtime to ensure that operations follow TDscript's evaluation rules. Operations involving unsupported operand types produce runtime errors.

### Value Printing

- **Numbers:** Printed without a trailing `.0` when the fractional part is zero; otherwise, printed using a consistent decimal representation.
- **Strings:** Printed without quotation marks.
- **Booleans:** Printed as `true` or `false`.
- **Null:** Printed as `null`.
- **Functions:** Printed as `<function name>`; native functions as `<native function name>`.

These formatting rules apply consistently to evaluated values and string conversion.

### Conditions and Truthiness

TDscript uses strict boolean evaluation. Conditions in `if`, `while`, and other conditional contexts must evaluate to a boolean. Values of other types produce a runtime error.

The `!` operator also accepts boolean operands only. Applying logical negation to a non-boolean value produces a runtime error.

A condition that is not a boolean fails with the runtime error `Condition must be a boolean.`

### Logical Operators

`and` and `or` follow the same strict boolean rule: their operands must be booleans, and the result is always `true` or `false`.

They short-circuit. The right side is evaluated only when the left side does not already decide the result:

- `false and X` is `false`, and `X` is never evaluated.
- `true or X` is `true`, and `X` is never evaluated.

When the right side is evaluated, it must also be a boolean. A non-boolean operand fails with the runtime error `Operands must be booleans.`

```text
print false and (1 / 0)   // false: the division never runs
print true or (1 / 0)     // true: the division never runs
```

### Control Flow

**`if` / `else`.** The condition is evaluated, then only the chosen branch runs. `else` is optional; without it, nothing runs when the condition is `false`. `else if` needs no extra grammar: it is an `else` whose statement is another `if`. A dangling `else` belongs to the nearest unmatched `if`.

**`while`.** The condition is checked before every iteration, so the body runs zero times if the condition starts out `false`.

**`for`.** `for (initializer, condition, increment) body` has three optional clauses separated by two required commas. The parser rewrites it into a block containing a `while` loop:

```text
for (var i = 0, i < 3, i = i + 1) {
  print i
}
```

becomes:

```text
{
  var i = 0
  while (i < 3) {
    {
      print i
    }
    i = i + 1
  }
}
```

A missing condition means `true`, so `for (,,)` loops forever. The outer block keeps the loop variable from leaking: `i` is not visible after the loop. All iterations share that single binding of `i`.

### Addition and String Concatenation

- Adding two numbers performs numeric addition.
- If either operand is a string, both operands are converted to their string representations and concatenated.
- If neither operand is a string, both operands must be numbers. Otherwise, evaluation produces a runtime error.

String conversion follows TDscript's value-printing rules.

### Equality

Values of the same type are compared by value. Values of different types are considered unequal, and two null values compare equal.

The `!=` operator returns the inverse of `==`.

### Evaluation Order

Binary expressions evaluate their left operand before their right operand. The operator is applied after both operands have been evaluated. The exceptions are `and` and `or`, which may skip their right operand (see *Logical Operators*). Call arguments are evaluated from left to right.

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

### Functions

**Declaring.** `function name(parameters) { body }` creates a function object that holds the parameter names, the body, and the environment where the declaration appeared (its *closure*). The declaration then binds `name` to that object in the current scope, like a `var`. A function's name is just a variable, so functions are first-class values.

**Calling.** A call `callee(arguments)` runs these steps:

1. Evaluate the callee, then the arguments from left to right, in the caller's environment.
2. Check that the callee is callable and that the number of arguments matches its arity.
3. Create a **new environment for this call whose parent is the function's closure**, not the caller's environment. This is what makes TDscript lexically scoped.
4. Define each parameter in that environment, bound to its argument.
5. Run the body in that environment.

Every call gets a fresh environment, so local variables do not carry over between calls, and recursion gets its own parameters at every level.

**Scope diagram:**

```text
Global Environment
│
├── greeting = "Hello"
├── greet → Function
│   └── Closure: Global Environment
│
└── rude → Function
    └── Closure: Global Environment

        rude() Call Environment
        └── greeting = "Go away"
```


**Results.** `return expression` ends the call and gives the value. A bare `return`, or reaching the end of the body, gives `null`. A `return` outside a function is a syntax error: `Can't return from top-level code.` Internally, `return` throws a signal that only the function call catches, so it works from inside nested `if`, `while`, and blocks.

Calling a function with the wrong number of arguments causes a runtime error (exit code 70). The error reports the expected number of arguments and the number actually provided.

**Lexical scope.** A name in a function body means what it meant where the function was written:

```text
var greeting = "Hello"
function greet() {
  print greeting
}
function rude() {
  var greeting = "Go away"
  greet()
}
rude()    // prints Hello: greet's parent is the global scope, not rude's
```

**Closures.** A function object keeps its closure alive, so a function can still use the variables of a call that has already returned. Each call of a factory creates a new environment, so two functions it returns have independent state:

```text
function makeCounter() {
  var count = 0
  function increment() {
    count = count + 1
    return count
  }
  return increment
}
var counter = makeCounter()
print counter()   // 1
print counter()   // 2
var other = makeCounter()
print other()     // 1: other has its own count
```

**Recursion.** A function's name is bound in the scope where it is declared, which is also its closure, so the body can call the function itself. Functions declared in the same scope can call each other (mutual recursion), as long as both are declared before the first call.

### Native Functions

Native functions are written in Kotlin and defined in the global scope before any user code runs. They are checked for arity exactly like user functions.

| Name | Arity | Returns | Description |
|---|---|---|---|
| `clock()` | 0 | number | Seconds since the Unix epoch, as a decimal number. |
| `type(value)` | 1 | string | One of `"number"`, `"string"`, `"boolean"`, `"null"`, or `"function"`. |

Output still uses the `print` statement; no native function prints.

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

Messages added in Lab 5:

| Message | Kind | Exit code |
|---|---|---|
| `Can't return from top-level code.` | syntax | 65 |
| `Condition must be a boolean.` | runtime | 70 |
| `Operands must be booleans.` | runtime | 70 |
| `Can only call functions.` | runtime | 70 |
| `Expected <n> arguments but got <m>.` | runtime | 70 |
| `Stack overflow.` | runtime | 70 |

## Testing conventions


| Folder | Activity | Mode | Flag |
|---|---|---|---|
| tests/lab0 | Basic interpreter test | sidecar | none |
| tests/lab1 | Scanner | sidecar | `--tokenize` |
| tests/lab2 | Parser | sidecar | `--parse` |
| tests/lab3 | Evaluator | inline | `--eval` |
| tests/lab4 | Context | inline | none |
| tests/lab5 | Functions | inline | none |

- Lab 1 tests verify tokenization and lexical behavior.
- Lab 2 tests verify parsing and operator precedence.
- Lab 3 tests verify expression evaluation and runtime behavior.
- Lab 4 tests verify statements, blocks, scope, shadowing, and error recovery.
- Lab 5 tests verify control flow, logical operators, functions, closures, native functions, and call errors.

Run the implemented lab tests locally with:

```bash
curl -sSL https://raw.githubusercontent.com/WhiteLicorice/cmsc-124-harness/v1.1/run_tests.py -o run_tests.py
./build.sh
python3 run_tests.py tests/lab0
python3 run_tests.py tests/lab1
python3 run_tests.py tests/lab2
python3 run_tests.py tests/lab3
python3 run_tests.py tests/lab4
python3 run_tests.py tests/lab5
```

## Design rationale

TDscript uses tower defense terminology as part of its language vocabulary so that its syntax can reflect concepts familiar to its intended users. Keywords such as `tower`, `wave`, `enemy`, `upgrade`, `ability`, `projectile`, and `map` are reserved for this purpose. For the same reason, the logical operators are the words `and` and `or` instead of symbols.

The scanner follows a conventional tokenization approach where whitespace is ignored, comments are skipped, and identifiers are checked against the language's reserved keywords.

## Known limitations

- Tower-defense entity declarations (`tower`, `wave`, `enemy`, ...) are reserved keywords but are not parsed yet.
- Functions can only be declared by name; anonymous function expressions are not supported.
- A `for` loop variable is shared by all iterations, so a function created inside a loop body sees the variable's final value.
- Very deep recursion stops with a `Stack overflow.` runtime error. The depth limit depends on the JVM's stack size.
- `--parse` prints only expression statements; other statements are parsed but not printed.
- A lexical error can cause an extra syntax error on the same line, because the parser never sees the invalid character.
- In the REPL, line numbers in error messages restart at 1 for each input.
- Block comments cannot be nested.
- There are no lists or other collections, and no remainder (`%`) operator.
- In the REPL, `else` must be on the same line as the `}` that closes the `if` branch (`} else {`). The REPL runs the `if` as soon as its braces are balanced, so an `else` on the next line arrives too late. In files, both styles work.

## Changelog

| Activity | What changed in the language                                                                                                                          |
| -------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| Lab 1 | Defined TDscript's lexical structure, including keywords, operators, literals, identifiers, comments, whitespace handling, and token output behavior. |
| Lab 2 | Implemented expression parsing, operator precedence, associativity, grouping, variables, and assignment expressions. |
| Lab 3 | Implemented AST expression evaluation, runtime values, strict boolean evaluation, string concatenation, comparisons, equality, runtime errors, `--eval`, and the interactive REPL. |
| Lab 4 | Decided variable scope and binding rules, including block scope, runtime binding, mutable variables, redeclaration behavior, uninitialized variables, undefined-name errors, and the environment operations. Added `print`, expression statements, and `{ }` blocks with nested scope. Newlines now produce `NEWLINE` tokens and end statements. Lab 1 continues to use `--tokenize`, and its expected output includes `NEWLINE` tokens. Lab 0 now runs a TDscript program using the default interpreter mode. `./run <file>` runs a program, while `--eval` also prints expression values. All lexical and syntax errors are reported before exiting with `65`. The REPL accepts multi-line blocks. |
| Lab 5 | Added `if`/`else`, `while`, and `for` (rewritten into `while` by the parser), and the short-circuiting `and`/`or` operators with strict boolean results. Added named functions as first-class values, with lexical closures, a fresh environment per call, `return`, recursion, and arity checking shared by user and native functions. Added the native functions `clock()` and `type(value)`. |
