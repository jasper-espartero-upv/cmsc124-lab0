class UserFunction(
    val declaration: Stmt.Function,
    private val closure: Environment
) : Callable {

    override fun arity(): Int {
        return declaration.params.size
    }

    override fun call(
        evaluator: Evaluator,
        arguments: List<Any?>
    ): Any? {
        val environment = Environment(closure)

        for (i in declaration.params.indices) {
            environment.define(
                declaration.params[i].lexeme,
                arguments[i]
            )
        }

        evaluator.executeBlock(declaration.body, environment)

        return null
    }
}