// anything that can be called: user functions and native functions.
// the evaluator checks arity once here for both, then calls call()
interface Callable {

    fun arity(): Int
    
    fun call(evaluator: Evaluator, arguments: List<Any?>): Any?
}
