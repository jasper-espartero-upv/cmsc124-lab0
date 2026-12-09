// Native functions are written in Kotlin and defined in the global scope
// before any user code runs. They implement Callable like user functions,
// so calls to them get the same arity check in Evaluator.evaluateCall.

fun defineNatives(globals: Environment) {
    globals.define("clock", Clock)
    globals.define("type", Type)
}

// clock() -> number: seconds since the Unix epoch
object Clock : Callable {
    override fun arity(): Int = 0

    override fun call(evaluator: Evaluator, arguments: List<Any?>): Any? {
        return System.currentTimeMillis() / 1000.0
    }

    override fun toString(): String = "<native function clock>"
}

// type(value) -> string: "number", "string", "boolean", "null", or "function"
object Type : Callable {
    override fun arity(): Int = 1

    override fun call(evaluator: Evaluator, arguments: List<Any?>): Any? {
        return when (arguments[0]) {
            null -> "null"
            is Double -> "number"
            is String -> "string"
            is Boolean -> "boolean"
            is Callable -> "function"
            else -> "unknown"
        }
    }

    override fun toString(): String = "<native function type>"
}
