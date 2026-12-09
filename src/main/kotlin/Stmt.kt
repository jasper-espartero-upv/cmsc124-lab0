sealed class Stmt {
    data class Expression(val expression: Expr) : Stmt()
    data class Print(val expression: Expr) : Stmt()
    data class Var(
        val name: Token,
        val initializer: Expr?
    ) : Stmt()
    data class Block(val statements: List<Stmt>) : Stmt()


    // Lab 5. "for" has no class of its own: the parser rewrites it into a While
    data class Function(

        val name: Token,

        val params: List<Token>,

        val body: List<Stmt>

    ) : Stmt()


    data class If(

        val keyword: Token,

        val condition: Expr,

        val thenBranch: Stmt,

        val elseBranch: Stmt?

    ) : Stmt()

    data class While(val keyword: Token, val condition: Expr, val body: Stmt) : Stmt()

    data class Return(val keyword: Token, val value: Expr?) : Stmt()
}