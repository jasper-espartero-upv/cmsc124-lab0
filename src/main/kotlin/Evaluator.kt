class Evaluator {

    // the outermost scope. native functions are defined here before user code runs,
    // and it stays the same while "environment" changes inside blocks and calls
    val globals = Environment()

    // Stores variable names and their current values.
    private var environment = globals

    init {
        defineNatives(globals)
    }

    fun evaluate(expr: Expr): Any? {
        return when (expr) {
            // Return the value directly for literals.
            is Expr.Literal -> expr.value

            // Evaluate the expression inside the parentheses.
            is Expr.Grouping ->
                evaluate(expr.expression)

            // Evaluate unary operators such as - and !.
            is Expr.Unary ->
                evaluateUnary(expr)

            // Evaluate binary operators such as +, -, and ==.
            is Expr.Binary ->
                evaluateBinary(expr)

            // "and" / "or": only evaluates the right side when it's needed
            is Expr.Logical ->
                evaluateLogical(expr)

            // Retrieve the value of an existing variable.
            is Expr.Variable ->
                environment.get(expr.name)

            // Evaluate the assigned value and store it.
            is Expr.Assign -> {
                val value = evaluate(expr.value)
                environment.assign(expr.name, value)
            }

            // a call: callee must be a Callable, argument count must match its arity
            is Expr.Call ->
                evaluateCall(expr)
        }
    }

    fun execute(stmt: Stmt): Any? {
        return when (stmt) {
            is Stmt.Expression ->
                evaluate(stmt.expression)

            is Stmt.Print -> {
                val value = evaluate(stmt.expression)
                println(stringify(value))
                null
            }

            is Stmt.Var -> {
                val value = stmt.initializer?.let { evaluate(it) }
                environment.define(stmt.name.lexeme, value)
                null
            }

            // a block runs in a new scope whose parent is the current scope
            is Stmt.Block -> {
                executeBlock(stmt.statements, Environment(environment))
                null
            }

            // declares a function: binds its name to a function object holding the current environment
            is Stmt.Function -> {
                val function = UserFunction(stmt, environment)
                environment.define(stmt.name.lexeme, function)
                null
            }

            // runs only the chosen branch
            is Stmt.If -> {
                if (evaluateCondition(stmt.keyword, stmt.condition)) {
                    execute(stmt.thenBranch)
                } else {
                    stmt.elseBranch?.let { execute(it) }
                }
                null
            }

            // checks the condition before every iteration, so the body can run zero times
            is Stmt.While -> {
                while (evaluateCondition(stmt.keyword, stmt.condition)) {
                    execute(stmt.body)
                }
                null
            }

            // throws a signal that only the function call catches
            is Stmt.Return -> {
                val value = stmt.value?.let { evaluate(it) }
                throw ReturnSignal(value)
            }

            // no else branch, Stmt is sealed, so the compiler rejects this
        }
    }

    fun executeBlock(statements: List<Stmt>, scope: Environment) {
        val previous = environment

        try {
            environment = scope

            for (statement in statements) {
                execute(statement)
            }
        } finally {
            environment = previous
        }
    }

    fun interpret(statements: List<Stmt>) {
        for (statement in statements) {
            execute(statement)
        }
    }

    private fun evaluateUnary(expr: Expr.Unary): Any? {
        val right = evaluate(expr.right)

        return when (expr.operator.type) {
            // Negate a number.
            TokenType.MINUS -> {
                if (right !is Double) {
                    runtimeError(expr.operator, "Operand must be a number.")
                }
                -right
            }

            // Reverse a boolean value.
            TokenType.BANG -> {
                if (right !is Boolean) {
                    runtimeError(expr.operator, "Operand must be a boolean.")
                }
                !right
            }

            else -> runtimeError(expr.operator, "Unsupported unary operator.")
        }
    }

    private fun evaluateBinary(expr: Expr.Binary): Any? {
        // Evaluate both operands before applying the operator.
        val left = evaluate(expr.left)
        val right = evaluate(expr.right)

        return when (expr.operator.type) {
            // Add numbers or concatenate if either operand is a string.
            TokenType.PLUS -> {
                if (left is String || right is String) {
                    stringify(left) + stringify(right)
                } else {
                    val (l, r) = requireNumbers(expr.operator, left, right)
                    l + r
                }
            }

            TokenType.MINUS -> {
                val (l, r) = requireNumbers(expr.operator, left, right)
                l - r
            }

            TokenType.STAR -> {
                val (l, r) = requireNumbers(expr.operator, left, right)
                l * r
            }

            TokenType.SLASH -> {
                val (l, r) = requireNumbers(expr.operator, left, right)

                if (r == 0.0) {
                    runtimeError(expr.operator, "Division by zero.")
                }

                l / r
            }

            // Comparison operators require numeric operands.
            TokenType.GREATER -> {
                val (l, r) = requireNumbers(expr.operator, left, right)
                l > r
            }

            TokenType.GREATER_EQUAL -> {
                val (l, r) = requireNumbers(expr.operator, left, right)
                l >= r
            }

            TokenType.LESS -> {
                val (l, r) = requireNumbers(expr.operator, left, right)
                l < r
            }

            TokenType.LESS_EQUAL -> {
                val (l, r) = requireNumbers(expr.operator, left, right)
                l <= r
            }

            // Equality compares values; inequality returns the opposite result.
            TokenType.EQUAL_EQUAL ->
                isEqual(left, right)

            TokenType.BANG_EQUAL ->
                !isEqual(left, right)

            else -> runtimeError(expr.operator, "Unsupported binary operator.")
        }
    }

    // Unlike binary operators, the right side is only evaluated when the left
    // side doesn't decide the result: "false and x" and "true or x" skip x.
    private fun evaluateLogical(expr: Expr.Logical): Boolean {
        val left = requireBoolean(expr.operator, evaluate(expr.left))

        if (expr.operator.type == TokenType.OR && left) return true
        if (expr.operator.type == TokenType.AND && !left) return false

        return requireBoolean(expr.operator, evaluate(expr.right))
    }

    // Conditions of "if" and "while" must be booleans (strict boolean rule from Lab 3).
    private fun evaluateCondition(keyword: Token, condition: Expr): Boolean {
        val value = evaluate(condition)

        if (value !is Boolean) {
            runtimeError(keyword, "Condition must be a boolean.")
        }

        return value
    }

    // Evaluates the callee, then the arguments left to right, then checks once,
    // for user and native functions alike, that the callee can be called with that many arguments.
    private fun evaluateCall(expr: Expr.Call): Any? {
        val callee = evaluate(expr.callee)
        val arguments = expr.arguments.map { evaluate(it) }

        if (callee !is Callable) {
            runtimeError(expr.paren, "Can only call functions.")
        }

        if (arguments.size != callee.arity()) {
            runtimeError(
                expr.paren,
                "Expected ${callee.arity()} arguments but got ${arguments.size}."
            )
        }

        return try {
            callee.call(this, arguments)
        } catch (error: StackOverflowError) {
            runtimeError(expr.paren, "Stack overflow.")
        }
    }

    // Ensures both operands are numbers before performing arithmetic.
    private fun requireNumbers(
        operator: Token,
        left: Any?,
        right: Any?
    ): Pair<Double, Double> {
        if (left !is Double || right !is Double) {
            runtimeError(operator, "Operands must be numbers.")
        }

        return Pair(left, right)
    }

    // Ensures an operand of "and" / "or" is a boolean.
    private fun requireBoolean(operator: Token, value: Any?): Boolean {
        if (value !is Boolean) {
            runtimeError(operator, "Operands must be booleans.")
        }

        return value
    }

    // Values of different types are unequal; two null values are equal.
    private fun isEqual(left: Any?, right: Any?): Boolean {
        if (left == null && right == null) return true
        if (left == null || right == null) return false
        if (left::class != right::class) return false

        return left == right
    }

    // Converts values to the format used for printing and string concatenation.
    fun stringify(value: Any?): String {
        return when (value) {
            null -> "null"
            is Boolean -> value.toString()
            is String -> value
            is Double -> {
                if (value.isFinite() && value == Math.floor(value)) {
                    value.toLong().toString()
                } else {
                    value.toString()
                }
            }
            else -> value.toString()
        }
    }

    // Reports a runtime error with the operator's source line.
    private fun runtimeError(
        token: Token,
        message: String
    ): Nothing {
        throw EvaluationError(token.line, message)
    }
}

// Carries the source line and message for an evaluation error.
class EvaluationError(
    val line: Int,
    message: String
) : RuntimeException(message)