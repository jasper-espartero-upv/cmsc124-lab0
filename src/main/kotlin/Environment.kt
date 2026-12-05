
class Environment(
    private val enclosing: Environment? = null
) {
    // Stores variables belonging to this scope.
    private val values = mutableMapOf<String, Any?>()

    // Creates or updates a variable in the current scope.
    fun define(name: String, value: Any?) {
        values[name] = value
    }

    // Gets a variable from this scope or an enclosing scope.
    fun get(name: Token): Any? {
        if (values.containsKey(name.lexeme)) {
            return values[name.lexeme]
        }

        if (enclosing != null) {
            return enclosing.get(name)
        }

        throw EvaluationError(
            name.line,
            "Undefined variable '${name.lexeme}'."
        )
    }

    // Updates an existing variable in this scope or an enclosing scope.
    fun assign(name: Token, value: Any?): Any? {
        if (values.containsKey(name.lexeme)) {
            values[name.lexeme] = value
            return value
        }

        if (enclosing != null) {
            return enclosing.assign(name, value)
        }

        throw EvaluationError(
            name.line,
            "Undefined variable '${name.lexeme}'."
        )
    }
}
